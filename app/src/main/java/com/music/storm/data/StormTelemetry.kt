package com.music.storm.data

import android.content.Context
import android.util.Base64
import com.music.storm.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight, privacy-safe anonymous active-user telemetry ping to Storm's Discord webhook.
 * Sends only an anonymous random install ID, app version, and session count — zero PII.
 */
object StormTelemetry {
    private const val PREFS_NAME = "storm_telemetry"
    private const val KEY_INSTALL_ID = "install_id"
    private const val KEY_SESSION_COUNT = "session_count"
    private const val KEY_LAST_PING_MS = "last_ping_ms"
    private const val MIN_PING_INTERVAL_MS = 30L * 60L * 1000L // throttle to once per 30 min

    // Base64-encoded Discord webhook URL
    private const val WEBHOOK_B64 =
        "aHR0cHM6Ly9kaXNjb3JkLmNvbS9hcGkvd2ViaG9va3MvMTU4Nzc2ODQ0Njk2NjU2MjkwNy8tVEdacUYxd3F5cS15d0EzcnpGeDRlNjFZSmtpcWo5NVRZX2YtRDhGSVVzZUVaaVh5OVY0YWFWaVZMVWVRNTRCS1hRZw=="

    private val sentThisProcess = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private fun webhookUrl(): String =
        String(Base64.decode(WEBHOOK_B64, Base64.DEFAULT), Charsets.UTF_8)

    fun reportSession(context: Context) {
        if (!sentThisProcess.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val lastPing = prefs.getLong(KEY_LAST_PING_MS, 0L)
                val installId = prefs.getString(KEY_INSTALL_ID, null)
                    ?: UUID.randomUUID().toString().also {
                        prefs.edit().putString(KEY_INSTALL_ID, it).apply()
                    }
                val sessions = prefs.getInt(KEY_SESSION_COUNT, 0) + 1
                prefs.edit().putInt(KEY_SESSION_COUNT, sessions).apply()
                if (now - lastPing < MIN_PING_INTERVAL_MS) return@launch

                val shortId = installId.take(8)
                val version = BuildConfig.VERSION_NAME
                val isFirstLaunch = sessions == 1
                val statusLabel = if (isFirstLaunch) "New user joined Storm" else "Active user online"

                val payload = JSONObject().apply {
                    put("username", "Storm Analytics")
                    put(
                        "embeds",
                        JSONArray().put(
                            JSONObject().apply {
                                put("title", "$statusLabel · v$version")
                                put(
                                    "description",
                                    "Anonymous user `$shortId` is using Storm (session #$sessions).",
                                )
                                put("color", if (isFirstLaunch) 0x30D158 else 0x0A84FF)
                            },
                        ),
                    )
                }

                val request = Request.Builder()
                    .url(webhookUrl())
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                http.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        prefs.edit().putLong(KEY_LAST_PING_MS, now).apply()
                    }
                }
            }
        }
    }
}
