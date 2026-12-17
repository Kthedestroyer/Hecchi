package eu.kanade.presentation.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.presentation.util.formatEpisodeNumber
import eu.kanade.tachiyomi.ui.tv.TvHomeScreenModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TvHomeScreen(
    state: TvHomeScreenModel.State,
    onClickResume: (AnimeHistoryWithRelations) -> Unit,
    onClickAnime: (Long) -> Unit,
    onClickSearch: () -> Unit,
    onClickBrowse: () -> Unit,
    onToggleIncognito: () -> Unit,
) {
    if (state.isLoading) return

    // Put the highlight back where it was when returning from the player or a details page
    var lastFocused by rememberSaveable { mutableStateOf<String?>(null) }
    val initialFocus = remember { FocusRequester() }
    val initialKey = remember {
        lastFocused
            ?: state.continueWatching.firstOrNull()?.let { "$CONTINUE_PREFIX${it.animeId}" }
            ?: state.newEpisodes.firstOrNull()?.let { "$NEW_PREFIX${it.id}" }
            ?: state.recentlyAdded.firstOrNull()?.let { "$ADDED_PREFIX${it.id}" }
            ?: KEY_BROWSE
    }
    LaunchedEffect(Unit) {
        delay(FOCUS_DELAY_MS)
        runCatching { initialFocus.requestFocus() }
    }

    fun Modifier.trackFocus(key: String): Modifier = this
        .then(if (key == initialKey) Modifier.focusRequester(initialFocus) else Modifier)
        .onFocusChanged { if (it.isFocused) lastFocused = key }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ActionButton(
                    text = stringResource(AYMR.strings.tv_search),
                    icon = Icons.Outlined.Search,
                    onClick = onClickSearch,
                    modifier = Modifier.trackFocus(KEY_SEARCH),
                )
                ActionButton(
                    text = stringResource(AYMR.strings.tv_browse),
                    icon = Icons.Outlined.Explore,
                    onClick = onClickBrowse,
                    modifier = Modifier.trackFocus(KEY_BROWSE),
                )
                ActionButton(
                    text = stringResource(
                        if (state.incognito) AYMR.strings.tv_incognito_on else AYMR.strings.tv_incognito_off,
                    ),
                    icon = if (state.incognito) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    onClick = onToggleIncognito,
                    modifier = Modifier.trackFocus(KEY_INCOGNITO),
                )
            }
        }

        if (state.incognito && state.continueWatching.isEmpty()) {
            item(key = "incognito-hint") { HintText(stringResource(AYMR.strings.tv_incognito_hint)) }
        }
        if (state.isEmpty) {
            item(key = "empty-hint") { HintText(stringResource(AYMR.strings.tv_empty_hint)) }
        }

        if (state.continueWatching.isNotEmpty()) {
            item(key = "continue") {
                CardRow(title = stringResource(AYMR.strings.tv_continue_watching)) {
                    items(state.continueWatching, key = { it.animeId }) { item ->
                        TvCard(
                            title = item.title,
                            subtitle = stringResource(
                                AYMR.strings.tv_episode_number,
                                formatEpisodeNumber(item.episodeNumber),
                            ),
                            cover = item.coverData,
                            onClick = { onClickResume(item) },
                            onLongClick = { onClickAnime(item.animeId) },
                            modifier = Modifier.trackFocus("$CONTINUE_PREFIX${item.animeId}"),
                        )
                    }
                }
            }
        }
        if (state.newEpisodes.isNotEmpty()) {
            item(key = "new") {
                LibraryRow(
                    title = stringResource(AYMR.strings.tv_unwatched),
                    entries = state.newEpisodes,
                    onClickAnime = onClickAnime,
                    cardModifier = { Modifier.trackFocus("$NEW_PREFIX$it") },
                )
            }
        }
        if (state.recentlyAdded.isNotEmpty()) {
            item(key = "added") {
                LibraryRow(
                    title = stringResource(AYMR.strings.tv_recently_added),
                    entries = state.recentlyAdded,
                    onClickAnime = onClickAnime,
                    cardModifier = { Modifier.trackFocus("$ADDED_PREFIX$it") },
                )
            }
        }
    }
}

@Composable
private fun LibraryRow(
    title: String,
    entries: ImmutableList<LibraryAnime>,
    onClickAnime: (Long) -> Unit,
    cardModifier: (Long) -> Modifier,
) {
    CardRow(title = title) {
        items(entries, key = { it.id }) { item ->
            TvCard(
                title = item.anime.title,
                subtitle = if (item.unseenCount > 0) {
                    stringResource(AYMR.strings.tv_unwatched_count, item.unseenCount.toInt())
                } else {
                    null
                },
                cover = item.anime.asAnimeCover(),
                onClick = { onClickAnime(item.id) },
                onLongClick = { onClickAnime(item.id) },
                modifier = cardModifier(item.id),
            )
        }
    }
}

@Composable
private fun CardRow(
    title: String,
    content: LazyListScope.() -> Unit,
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )
        LazyRow(
            // Vertical padding leaves room for the focused card to grow
            contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
    }
}

@Composable
private fun TvCard(
    title: String,
    subtitle: String?,
    cover: Any,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) FOCUSED_SCALE else 1f, label = "cardScale")

    Column(
        modifier = modifier
            .width(CardWidth)
            .scale(scale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        ItemCover.Book(
            data = cover,
            contentDescription = title,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 3.dp,
                    color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = MaterialTheme.shapes.medium,
                ),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = subtitle.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    FilledTonalButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.border(
            width = 3.dp,
            color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
            shape = MaterialTheme.shapes.extraLarge,
        ),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null)
            Text(text = text)
        }
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = ScreenPadding),
    )
}

private val ScreenPadding = 32.dp
private val CardWidth = 140.dp
private const val FOCUSED_SCALE = 1.08f
private const val FOCUS_DELAY_MS = 100L

private const val CONTINUE_PREFIX = "continue-"
private const val NEW_PREFIX = "new-"
private const val ADDED_PREFIX = "added-"
private const val KEY_SEARCH = "search"
private const val KEY_BROWSE = "browse"
private const val KEY_INCOGNITO = "incognito"
