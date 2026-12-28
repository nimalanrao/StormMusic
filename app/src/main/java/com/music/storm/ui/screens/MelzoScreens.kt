package com.music.storm.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.storm.data.model.HomeChip
import com.music.storm.data.model.HomeShelf
import com.music.storm.data.model.MoodGenre
import com.music.storm.data.model.MoodGenreSection
import com.music.storm.data.model.ShelfItem
import com.music.storm.data.model.UiState
import com.music.storm.ui.components.MessageState
import com.music.storm.ui.components.PullToRefresh
import com.music.storm.ui.components.ShimmerBox
import com.music.storm.ui.theme.MelzoAccent
import com.music.storm.ui.theme.MelzoCardSurface
import com.music.storm.ui.theme.MelzoMuted
import kotlin.math.abs

private val MelzoPageBg = Color(0xFF121212)
private val MelzoTileColors = listOf(
    Color(0xFFE8115B),
    Color(0xFF1E3264),
    Color(0xFF8D67AB),
    Color(0xFFE13300),
    Color(0xFF148A08),
    Color(0xFFBC5900),
    Color(0xFF0D73EC),
    Color(0xFFAF2896),
    Color(0xFF477D95),
    Color(0xFFDC148C),
    Color(0xFF006450),
    Color(0xFF777777),
)

/**
 * 1:1 Melzo Home screen ported from Melzo's `HomeScreen.kt`:
 * - Sticky top header with vertical fade gradient, 34dp circular avatar, and green/dark pill filter chips
 * - 2-column 48dp shortcut grid (`4dp` rounded `#2A2A2A` tiles with 48dp cover + bold 12sp 2-line title)
 * - Horizontal `150dp` feed carousels (`21sp` bold section title, `8dp` rounded covers / circular artist covers)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MelzoHomeScreen(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    chips: List<HomeChip>,
    selectedChip: HomeChip?,
    onChipSelect: ((HomeChip?) -> Unit)?,
    listenerName: String?,
    avatarUrl: String?,
    onOpenSettings: () -> Unit,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier.background(MelzoPageBg),
    ) {
        val shelves = (state as? UiState.Success)?.data.orEmpty()
        val shortcutItems = remember(shelves) {
            shelves.firstOrNull()?.items?.take(8).orEmpty()
        }
        val carouselShelves = remember(shelves, shortcutItems) {
            if (shortcutItems.size >= 4 && shelves.size > 1) shelves.drop(1) else shelves
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MelzoPageBg),
        ) {
            stickyHeader {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to MelzoPageBg,
                                0.65f to MelzoPageBg.copy(alpha = 0.88f),
                                1f to Color.Transparent,
                            ),
                        )
                        .statusBarsPadding()
                        .padding(bottom = 10.dp),
                ) {
                    MelzoHomeHeaderRow(
                        listenerName = listenerName,
                        avatarUrl = avatarUrl,
                        chips = chips,
                        selectedChip = selectedChip,
                        onChipSelect = onChipSelect,
                        onAvatarClick = onOpenSettings,
                    )
                }
            }

            when (state) {
                UiState.Loading -> {
                    item {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            repeat(3) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                ) {
                                    ShimmerBox(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(4.dp)))
                                    ShimmerBox(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(4.dp)))
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        MessageState(state.message, actionLabel = "Retry", onAction = onRetry)
                    }
                }
                is UiState.Success -> {
                    if (shortcutItems.isNotEmpty()) {
                        item(key = "melzo_shortcuts") {
                            MelzoShortcutGrid(
                                items = shortcutItems,
                                shelfTitle = shelves.firstOrNull()?.title ?: "Quick picks",
                                onItemClick = onItemClick,
                                onItemLongPress = onItemLongPress,
                            )
                        }
                    }
                    items(
                        items = carouselShelves,
                        key = { "${it.title}_${it.items.size}" },
                    ) { shelf ->
                        MelzoHomeFeedSection(
                            shelf = shelf,
                            onItemClick = { item -> onItemClick(item, shelf.title) },
                            onItemLongPress = onItemLongPress,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MelzoHomeHeaderRow(
    listenerName: String?,
    avatarUrl: String?,
    chips: List<HomeChip>,
    selectedChip: HomeChip?,
    onChipSelect: ((HomeChip?) -> Unit)?,
    onAvatarClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val initial = listenerName?.trim()?.firstOrNull()?.uppercase() ?: "S"
        Box(
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onAvatarClick,
                )
                .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE8622C)),
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Profile",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = initial,
                        color = Color.Black,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(end = 16.dp),
        ) {
            MelzoFilterPill(
                label = "All",
                selected = selectedChip == null,
                onClick = { onChipSelect?.invoke(null) },
            )
            chips.forEach { chip ->
                val isSelected = selectedChip?.params == chip.params
                MelzoFilterPill(
                    label = chip.title,
                    selected = isSelected,
                    onClick = { onChipSelect?.invoke(if (isSelected) null else chip) },
                )
            }
        }
    }
}

@Composable
private fun MelzoFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) MelzoAccent else MelzoCardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MelzoShortcutGrid(
    items: List<ShelfItem>,
    shelfTitle: String,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 640.dp) 4 else 2
        Column(Modifier.fillMaxWidth()) {
            items.chunked(cols).forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    rowItems.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MelzoCardSurface)
                                .combinedClickable(
                                    onClick = { onItemClick(item, shelfTitle) },
                                    onLongClick = { onItemLongPress(item) },
                                ),
                        ) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(Color(0xFF1F1F1F)),
                            )
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MelzoHomeFeedSection(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: (ShelfItem) -> Unit,
) {
    if (shelf.items.isEmpty()) return
    Text(
        text = shelf.title,
        color = Color.White,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 6.dp),
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        items(shelf.items) { item ->
            val isArtist = item.browseId?.startsWith("UC") == true
            Column(
                horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
                modifier = Modifier
                    .width(156.dp)
                    .combinedClickable(
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongPress(item) },
                    )
                    .padding(6.dp),
            ) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(144.dp)
                        .clip(if (isArtist) CircleShape else RoundedCornerShape(8.dp))
                        .background(MelzoCardSurface),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        color = MelzoMuted,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
                    )
                }
            }
        }
    }
}

/**
 * 1:1 Melzo Explore / Browse All screen ported from Melzo's `SearchScreen.kt` (`BrowseAllSection` + `BrowseCategoryTile`):
 * - Bold `22sp` "Browse all" header on `#121212`
 * - 2-column (auto-expanding on tablets) `96dp` tall `8dp`-rounded vibrant Spotify category cards
 * - Bold `16sp` white title top-left + `64dp` `25°`-rotated cover anchored at `BottomEnd` with `offset(16.dp, 10.dp)`
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MelzoExploreScreen(
    state: UiState<List<MoodGenreSection>>,
    listState: LazyListState,
    onCategoryClick: (MoodGenre) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier.background(MelzoPageBg),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MelzoPageBg)) {
            val cols = (maxWidth / 200.dp).toInt().coerceIn(2, 4)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                ),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "melzo_explore_title") {
                    Text(
                        text = "Browse all",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
                when (state) {
                    UiState.Loading -> {
                        item {
                            Column(Modifier.padding(horizontal = 12.dp)) {
                                repeat(5) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    ) {
                                        repeat(cols) {
                                            ShimmerBox(Modifier.weight(1f).height(96.dp).clip(RoundedCornerShape(8.dp)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            MessageState(state.message, actionLabel = "Retry", onAction = onRetry)
                        }
                    }
                    is UiState.Success -> {
                        val categories = state.data
                            .flatMap(MoodGenreSection::items)
                            .distinctBy { it.browseId to it.params }
                        val rows = categories.chunked(cols)
                        items(rows, key = { row -> row.first().let { "${it.browseId}|${it.params}" } }) { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                row.forEach { category ->
                                    val tileColor = remember(category.stripeColor, category.title) {
                                        category.stripeColor?.let { Color(it.toInt()) }
                                            ?: MelzoTileColors[abs(category.title.hashCode()) % MelzoTileColors.size]
                                    }
                                    MelzoBrowseCategoryTile(
                                        name = category.title,
                                        color = tileColor,
                                        coverUrl = category.thumbnailUrl,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onCategoryClick(category) },
                                    )
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MelzoBrowseCategoryTile(
    name: String,
    color: Color,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .clickable(onClick = onClick),
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(64.dp)
                    .offset(x = 16.dp, y = 10.dp)
                    .rotate(25f)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
        Text(
            text = name,
            color = Color.White,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .padding(end = 44.dp),
        )
    }
}

/**
 * 1:1 Melzo Library screen ported from Melzo's `LibraryScreeen.kt`:
 * - Bold `22sp` "Your Library" header with Create (+), inline Search toggle, Grid/List toggle, and profile avatar
 * - Horizontal filter pills (`All`, `Playlists`, `Albums`, `Artists`, `Device`)
 * - 64dp rows in list mode or 3-column square/circle grid in grid mode
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MelzoLibraryScreen(
    state: UiState<List<HomeShelf>>,
    deviceItems: List<ShelfItem>,
    listState: LazyListState,
    listenerName: String?,
    avatarUrl: String?,
    onShelfItemClick: (ShelfItem) -> Unit,
    onShelfItemLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var gridView by rememberSaveable { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf("All") }

    val shelves = (state as? UiState.Success)?.data.orEmpty()
    val allEntries = remember(shelves, deviceItems, activeFilter, searchQuery) {
        val base = when (activeFilter) {
            "Device" -> deviceItems
            "All" -> shelves.flatMap { it.items } + deviceItems
            else -> shelves.filter { it.title.contains(activeFilter, ignoreCase = true) }.flatMap { it.items }
        }
        val q = searchQuery.trim()
        if (q.isBlank()) base else base.filter {
            it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
        }
    }

    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier.background(MelzoPageBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MelzoPageBg)
                .statusBarsPadding(),
        ) {
            // Header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE8622C))
                        .clickable(onClick = onOpenSettings),
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = listenerName?.trim()?.firstOrNull()?.uppercase() ?: "S",
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Your Library",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search library",
                    tint = if (searchActive) MelzoAccent else Color.White,
                    modifier = Modifier
                        .clickable {
                            searchActive = !searchActive
                            if (!searchActive) searchQuery = ""
                        }
                        .padding(horizontal = 8.dp)
                        .size(24.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New playlist",
                    tint = Color.White,
                    modifier = Modifier
                        .clickable(onClick = onNewPlaylist)
                        .padding(horizontal = 6.dp)
                        .size(26.dp),
                )
            }

            if (searchActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MelzoCardSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Search, null, tint = MelzoMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                        cursorBrush = SolidColor(MelzoAccent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text("Find in Your Library", color = MelzoMuted, fontSize = 14.sp)
                            }
                            inner()
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = MelzoMuted,
                            modifier = Modifier.size(18.dp).clickable { searchQuery = "" },
                        )
                    }
                }
            }

            // Filter chips + List/Grid toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                ) {
                    listOf("All", "Playlists", "Albums", "Artists", "Device").forEach { chip ->
                        MelzoFilterPill(
                            label = chip,
                            selected = activeFilter == chip,
                            onClick = { activeFilter = chip },
                        )
                    }
                }
                Icon(
                    imageVector = if (gridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle grid",
                    tint = Color.White,
                    modifier = Modifier
                        .clickable { gridView = !gridView }
                        .padding(8.dp)
                        .size(20.dp),
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                when (state) {
                    UiState.Loading -> {
                        item {
                            Column(Modifier.padding(16.dp)) {
                                repeat(6) {
                                    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ShimmerBox(Modifier.size(64.dp).clip(RoundedCornerShape(4.dp)))
                                        Spacer(Modifier.width(12.dp))
                                        ShimmerBox(Modifier.height(16.dp).fillMaxWidth(0.55f).clip(RoundedCornerShape(4.dp)))
                                    }
                                }
                            }
                        }
                    }
                    is UiState.Error -> {
                        item { MessageState(state.message, actionLabel = "Retry", onAction = onRetry) }
                    }
                    is UiState.Success -> {
                        if (gridView) {
                            val rows = allEntries.chunked(3)
                            items(rows) { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    row.forEach { item ->
                                        val isArtist = item.browseId?.startsWith("UC") == true
                                        Column(
                                            horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
                                            modifier = Modifier
                                                .weight(1f)
                                                .combinedClickable(
                                                    onClick = { onShelfItemClick(item) },
                                                    onLongClick = { onShelfItemLongPress(item) },
                                                ),
                                        ) {
                                            AsyncImage(
                                                model = item.thumbnailUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(if (isArtist) CircleShape else RoundedCornerShape(6.dp))
                                                    .background(MelzoCardSurface),
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = item.title,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    color = MelzoMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        } else {
                            items(allEntries) { item ->
                                val isArtist = item.browseId?.startsWith("UC") == true
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { onShelfItemClick(item) },
                                            onLongClick = { onShelfItemLongPress(item) },
                                        )
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(if (isArtist) CircleShape else RoundedCornerShape(4.dp))
                                            .background(MelzoCardSurface),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                color = MelzoMuted,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
