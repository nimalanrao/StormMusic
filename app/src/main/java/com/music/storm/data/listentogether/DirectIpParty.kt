package com.music.storm.data.listentogether

import android.os.SystemClock
import com.music.storm.data.DebugLog as Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

/**
 * Raw direct IP-to-IP (unencrypted TCP) Listen Together peer engine.
 *
 * No relay server, no TLS, no IP masking — one device opens a TCP [ServerSocket]
 * and peers connect directly to `<ip>:<port>`. Feeds into [ListenTogether]'s
 * [StateFlow] so [com.music.storm.playback.PartySync] stays synchronized identically
 * to relay parties.
 */
object DirectIpParty {

    const val DEFAULT_PORT = 45890
    private const val TAG = "DirectIpParty"

    enum class Role { NONE, HOST, CLIENT }

    data class DirectInfo(
        val role: Role = Role.NONE,
        val address: String = "",
        val port: Int = DEFAULT_PORT,
        val error: String? = null,
    ) {
        val active: Boolean get() = role != Role.NONE
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _info = MutableStateFlow(DirectInfo())
    val info: StateFlow<DirectInfo> = _info.asStateFlow()

    val isActive: Boolean get() = _info.value.active

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var clientSocket: Socket? = null
    @Volatile private var clientWriter: BufferedWriter? = null
    @Volatile private var hostJob: Job? = null
    @Volatile private var clientJob: Job? = null

    /** Estimated offset: `hostWallClockMs - SystemClock.elapsedRealtime()`. */
    @Volatile private var hostClockOffsetMs: Long = 0L
    @Volatile private var clockMeasured: Boolean = false
    @Volatile private var lastRttMs: Long = 0L

    private val playbackSeq = AtomicLong(1L)
    private val queueSeq = AtomicLong(1L)
    private val localMemberId = UUID.randomUUID().toString().take(8)

    private data class PeerConn(
        val id: String,
        var name: String,
        val socket: Socket,
        val writer: BufferedWriter,
    )

    private val peers = CopyOnWriteArrayList<PeerConn>()

    fun estimatedHostNowMs(): Long? {
        if (!isActive) return null
        if (_info.value.role == Role.HOST) return System.currentTimeMillis()
        if (!clockMeasured) return null
        return SystemClock.elapsedRealtime() + hostClockOffsetMs
    }

    fun detectLocalIpv4(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = interfaces
                .filter { !it.isLoopback && it.isUp }
                .flatMap { iface ->
                    iface.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
                        .map { iface.name to it.hostAddress.orEmpty() }
                }
            // Prefer Wi-Fi / LAN interfaces over cellular if available.
            candidates.firstOrNull { (name, _) ->
                name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("en")
            }?.second ?: candidates.firstOrNull()?.second ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    suspend fun startHost(displayName: String, port: Int = DEFAULT_PORT): Result<String> = withContext(Dispatchers.IO) {
        stop()
        runCatching {
            val server = ServerSocket()
            server.reuseAddress = true
            server.bind(InetSocketAddress(port))
            serverSocket = server

            val localIp = detectLocalIpv4()
            val addr = "$localIp:$port"
            val hostName = displayName.ifBlank { "Host" }
            val hostMember = PartyMember(
                memberId = localMemberId,
                userId = "ip-host",
                displayName = hostName,
                isHost = true,
                connected = true,
                joinedAtMs = System.currentTimeMillis(),
            )
            playbackSeq.set(1L)
            queueSeq.set(1L)
            clockMeasured = true
            lastRttMs = 0L

            _info.value = DirectInfo(role = Role.HOST, address = addr, port = port)
            ListenTogether.applyDirectIpState(
                ListenTogether.State(
                    code = "IP:$addr",
                    you = hostMember,
                    members = listOf(hostMember),
                    maxMembers = 8,
                    hostOnlyControl = false,
                    playback = PartyPlayback(seq = 1L),
                    queue = PartyQueue(seq = 1L),
                    connection = ListenTogether.Connection.LIVE,
                    clockSynced = true,
                    roundTripMs = 0L,
                ),
            )

            hostJob = scope.launch {
                try {
                    while (isActive && !server.isClosed) {
                        val sock = server.accept()
                        sock.tcpNoDelay = true
                        launch { handlePeer(sock) }
                    }
                } catch (_: Exception) {
                    // Server socket closed on stop().
                }
            }
            addr
        }.onFailure { err ->
            Log.w(TAG, "host failed: ${err.message}")
            _info.value = DirectInfo(error = err.message ?: "Could not open port $port")
        }
    }

    suspend fun joinHost(rawAddress: String, displayName: String): Result<String> = withContext(Dispatchers.IO) {
        stop()
        val trimmed = rawAddress.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .removePrefix("tcp://")
            .substringBefore("/")
        if (trimmed.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a host IP address (e.g. 192.168.1.42:45890)"))
        }
        val hostPart = trimmed.substringBeforeLast(':', trimmed)
        val portPart = trimmed.substringAfterLast(':', "").toIntOrNull() ?: DEFAULT_PORT
        if (portPart !in 1..65535) {
            return@withContext Result.failure(IllegalArgumentException("Port must be between 1 and 65535"))
        }

        runCatching {
            val sock = Socket()
            sock.tcpNoDelay = true
            sock.connect(InetSocketAddress(hostPart, portPart), 6_000)
            clientSocket = sock
            val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            clientWriter = writer

            val addr = "$hostPart:$portPart"
            val myName = displayName.ifBlank { "Peer" }
            clockMeasured = false
            lastRttMs = 0L

            _info.value = DirectInfo(role = Role.CLIENT, address = addr, port = portPart)
            val me = PartyMember(
                memberId = localMemberId,
                userId = "ip-peer",
                displayName = myName,
                isHost = false,
                connected = true,
            )
            ListenTogether.applyDirectIpState(
                ListenTogether.State(
                    code = "IP:$addr",
                    you = me,
                    members = listOf(me),
                    maxMembers = 8,
                    connection = ListenTogether.Connection.LIVE,
                    clockSynced = false,
                ),
            )

            // Say hello to host
            writeLine(
                writer,
                buildJsonObject {
                    put("type", "hello")
                    put("memberId", localMemberId)
                    put("displayName", myName)
                }.toString(),
            )

            clientJob = scope.launch {
                val pingJob = launch {
                    repeat(3) {
                        sendPing(writer)
                        delay(250)
                    }
                    while (isActive && !sock.isClosed) {
                        delay(5_000)
                        sendPing(writer)
                    }
                }
                try {
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        handleHostMessage(line)
                    }
                } catch (_: Exception) {
                } finally {
                    pingJob.cancel()
                    if (_info.value.role == Role.CLIENT) {
                        stop(errorMessage = "Disconnected from $addr")
                    }
                }
            }
            addr
        }.onFailure { err ->
            Log.w(TAG, "join failed: ${err.message}")
            _info.value = DirectInfo(error = err.message ?: "Could not connect to $trimmed")
        }
    }

    fun sendControl(frame: JsonObject) {
        when (_info.value.role) {
            Role.HOST -> {
                val senderName = ListenTogether.state.value.you?.displayName ?: "Host"
                applyControlOnHost(frame, localMemberId, senderName)
            }
            Role.CLIENT -> {
                val writer = clientWriter ?: return
                scope.launch {
                    runCatching { writeLine(writer, frame.toString()) }
                }
            }
            Role.NONE -> Unit
        }
    }

    fun stop(errorMessage: String? = null) {
        hostJob?.cancel()
        hostJob = null
        clientJob?.cancel()
        clientJob = null

        runCatching { serverSocket?.close() }
        serverSocket = null

        runCatching { clientSocket?.close() }
        clientSocket = null
        clientWriter = null

        peers.forEach { peer -> runCatching { peer.socket.close() } }
        peers.clear()

        clockMeasured = false
        lastRttMs = 0L
        _info.value = DirectInfo(role = Role.NONE, error = errorMessage)
        if (ListenTogether.state.value.code?.startsWith("IP:") == true) {
            ListenTogether.applyDirectIpState(ListenTogether.State(error = errorMessage))
        }
    }

    private fun handlePeer(sock: Socket) {
        val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
        val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
        val peerId = UUID.randomUUID().toString().take(8)
        val peer = PeerConn(
            id = peerId,
            name = sock.inetAddress?.hostAddress ?: "Peer",
            socket = sock,
            writer = writer,
        )
        peers += peer
        refreshHostMembersAndBroadcast()

        try {
            while (!sock.isClosed) {
                val line = reader.readLine() ?: break
                val msg = runCatching { json.parseToJsonElement(line).jsonObject }.getOrNull() ?: continue
                when (msg["type"]?.jsonPrimitive?.content) {
                    "hello" -> {
                        val name = msg["displayName"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                        if (name != null) peer.name = name
                        refreshHostMembersAndBroadcast()
                    }
                    "ping" -> {
                        val t0 = msg["t0"]?.jsonPrimitive?.longOrNull ?: 0L
                        val pong = buildJsonObject {
                            put("type", "pong")
                            put("t0", t0)
                            put("hostNowMs", System.currentTimeMillis())
                        }.toString()
                        runCatching { writeLine(writer, pong) }
                    }
                    "control" -> {
                        if (!ListenTogether.state.value.hostOnlyControl) {
                            applyControlOnHost(msg, peer.id, peer.name)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            peers.remove(peer)
            runCatching { sock.close() }
            if (_info.value.role == Role.HOST) {
                refreshHostMembersAndBroadcast()
            }
        }
    }

    private fun applyControlOnHost(frame: JsonObject, byId: String, byName: String) {
        val action = frame["action"]?.jsonPrimitive?.content ?: return
        val current = ListenTogether.state.value
        val now = System.currentTimeMillis()
        var nextPlayback = current.playback
        var nextQueue = current.queue
        var nextHostOnly = current.hostOnlyControl

        when (action) {
            "play" -> {
                val pos = frame["positionMs"]?.jsonPrimitive?.longOrNull
                    ?: ListenTogether.partyPositionMs()
                    ?: current.playback.positionMs
                val startAnchor = now + 220L
                nextPlayback = current.playback.copy(
                    seq = playbackSeq.incrementAndGet(),
                    isPlaying = true,
                    positionMs = pos,
                    anchorMs = startAnchor,
                    effectivePositionMs = pos,
                    updatedBy = byId,
                    updatedAtMs = now,
                )
            }
            "pause" -> {
                val pos = frame["positionMs"]?.jsonPrimitive?.longOrNull
                    ?: ListenTogether.partyPositionMs()
                    ?: current.playback.positionMs
                nextPlayback = current.playback.copy(
                    seq = playbackSeq.incrementAndGet(),
                    isPlaying = false,
                    positionMs = pos,
                    anchorMs = now,
                    effectivePositionMs = pos,
                    updatedBy = byId,
                    updatedAtMs = now,
                )
            }
            "seek" -> {
                val pos = frame["positionMs"]?.jsonPrimitive?.longOrNull ?: return
                nextPlayback = current.playback.copy(
                    seq = playbackSeq.incrementAndGet(),
                    positionMs = pos,
                    anchorMs = now,
                    effectivePositionMs = pos,
                    updatedBy = byId,
                    updatedAtMs = now,
                )
            }
            "setTrack" -> {
                val trackEl = frame["track"] ?: return
                val track = runCatching { json.decodeFromJsonElement(PartyTrack.serializer(), trackEl) }.getOrNull() ?: return
                val pos = frame["positionMs"]?.jsonPrimitive?.longOrNull ?: 0L
                val playing = frame["isPlaying"]?.jsonPrimitive?.booleanOrNull ?: true
                val idx = current.queue.items.indexOfFirst { it.videoId == track.videoId }
                nextPlayback = current.playback.copy(
                    seq = playbackSeq.incrementAndGet(),
                    track = track,
                    queueIndex = if (idx >= 0) idx else current.playback.queueIndex,
                    isPlaying = playing,
                    positionMs = pos,
                    anchorMs = if (playing) now + 220L else now,
                    effectivePositionMs = pos,
                    updatedBy = byId,
                    startedBy = byId,
                    startedByName = byName,
                    updatedAtMs = now,
                )
            }
            "setQueue" -> {
                val tracksEl = frame["queue"] ?: return
                val items = runCatching {
                    json.decodeFromJsonElement(ListSerializer(PartyTrack.serializer()), tracksEl)
                }.getOrNull() ?: return
                val idx = frame["queueIndex"]?.jsonPrimitive?.intOrNull ?: 0
                val newQSeq = queueSeq.incrementAndGet()
                nextQueue = PartyQueue(seq = newQSeq, index = idx, items = items)
                nextPlayback = current.playback.copy(
                    seq = playbackSeq.incrementAndGet(),
                    queueSeq = newQSeq,
                    queueLength = items.size,
                    queueIndex = idx,
                    updatedBy = byId,
                    updatedAtMs = now,
                )
            }
            "queueMove" -> {
                val from = frame["fromIndex"]?.jsonPrimitive?.intOrNull ?: return
                val to = frame["toIndex"]?.jsonPrimitive?.intOrNull ?: return
                val list = current.queue.items.toMutableList()
                if (from in list.indices && to in list.indices) {
                    val item = list.removeAt(from)
                    list.add(to, item)
                    val newQSeq = queueSeq.incrementAndGet()
                    nextQueue = current.queue.copy(seq = newQSeq, items = list)
                    nextPlayback = current.playback.copy(
                        seq = playbackSeq.incrementAndGet(),
                        queueSeq = newQSeq,
                        queueLength = list.size,
                        updatedBy = byId,
                        updatedAtMs = now,
                    )
                }
            }
            "setHostOnlyControl" -> {
                if (byId == localMemberId) {
                    nextHostOnly = frame["enabled"]?.jsonPrimitive?.booleanOrNull ?: nextHostOnly
                }
            }
            else -> return
        }

        ListenTogether.applyDirectIpState(
            current.copy(
                hostOnlyControl = nextHostOnly,
                playback = nextPlayback,
                queue = nextQueue,
            ),
        )
        broadcastHostState()
    }

    private fun refreshHostMembersAndBroadcast() {
        val current = ListenTogether.state.value
        val hostMember = current.you ?: PartyMember(
            memberId = localMemberId,
            userId = "ip-host",
            displayName = "Host",
            isHost = true,
            connected = true,
        )
        val allMembers = buildList {
            add(hostMember)
            peers.forEach { p ->
                add(
                    PartyMember(
                        memberId = p.id,
                        userId = "ip-peer",
                        displayName = p.name,
                        isHost = false,
                        connected = true,
                    ),
                )
            }
        }
        ListenTogether.applyDirectIpState(current.copy(members = allMembers))
        broadcastHostState()
    }

    private fun broadcastHostState() {
        val st = ListenTogether.state.value
        val payload = buildJsonObject {
            put("type", "state")
            put("hostOnlyControl", st.hostOnlyControl)
            put("playback", json.encodeToJsonElement(PartyPlayback.serializer(), st.playback))
            put("queue", json.encodeToJsonElement(PartyQueue.serializer(), st.queue))
            put("members", json.encodeToJsonElement(ListSerializer(PartyMember.serializer()), st.members))
        }.toString()
        scope.launch {
            peers.forEach { peer ->
                runCatching { writeLine(peer.writer, payload) }
            }
        }
    }

    private fun handleHostMessage(line: String) {
        val msg = runCatching { json.parseToJsonElement(line).jsonObject }.getOrNull() ?: return
        when (msg["type"]?.jsonPrimitive?.content) {
            "pong" -> {
                val t0 = msg["t0"]?.jsonPrimitive?.longOrNull ?: return
                val hostNow = msg["hostNowMs"]?.jsonPrimitive?.longOrNull ?: return
                val nowMono = SystemClock.elapsedRealtime()
                val rtt = (nowMono - t0).coerceAtLeast(0L)
                val estHostAtNow = hostNow + rtt / 2L
                hostClockOffsetMs = estHostAtNow - nowMono
                clockMeasured = true
                lastRttMs = rtt
                val cur = ListenTogether.state.value
                ListenTogether.applyDirectIpState(cur.copy(clockSynced = true, roundTripMs = rtt))
            }
            "state" -> {
                val pb = msg["playback"]?.let {
                    runCatching { json.decodeFromJsonElement(PartyPlayback.serializer(), it) }.getOrNull()
                }
                val q = msg["queue"]?.let {
                    runCatching { json.decodeFromJsonElement(PartyQueue.serializer(), it) }.getOrNull()
                }
                val members = msg["members"]?.let {
                    runCatching { json.decodeFromJsonElement(ListSerializer(PartyMember.serializer()), it) }.getOrNull()
                }
                val hostOnly = msg["hostOnlyControl"]?.jsonPrimitive?.booleanOrNull
                val cur = ListenTogether.state.value
                ListenTogether.applyDirectIpState(
                    cur.copy(
                        hostOnlyControl = hostOnly ?: cur.hostOnlyControl,
                        playback = pb ?: cur.playback,
                        queue = q ?: cur.queue,
                        members = members ?: cur.members,
                        connection = ListenTogether.Connection.LIVE,
                        clockSynced = clockMeasured,
                        roundTripMs = lastRttMs,
                    ),
                )
            }
        }
    }

    private fun sendPing(writer: BufferedWriter) {
        val ping = buildJsonObject {
            put("type", "ping")
            put("t0", SystemClock.elapsedRealtime())
        }.toString()
        runCatching { writeLine(writer, ping) }
    }

    private fun writeLine(writer: BufferedWriter, line: String) {
        synchronized(writer) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }
}
