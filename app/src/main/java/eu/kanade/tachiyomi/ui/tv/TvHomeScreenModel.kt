package eu.kanade.tachiyomi.ui.tv

import androidx.compose.runtime.Immutable
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import eu.kanade.domain.base.BasePreferences
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import tachiyomi.core.common.preference.toggle
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.anime.LibraryAnime
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

class TvHomeScreenModel(
    private val getHistory: GetAnimeHistory = Injekt.get(),
    private val getLibraryAnime: GetLibraryAnime = Injekt.get(),
    private val getNextEpisodes: GetNextEpisodes = Injekt.get(),
    private val basePreferences: BasePreferences = Injekt.get(),
) : StateScreenModel<TvHomeScreenModel.State>(State()) {

    init {
        screenModelScope.launchIO {
            combine(
                getHistory.subscribe(""),
                getLibraryAnime.subscribe(),
                basePreferences.incognitoMode().changes(),
            ) { history, library, incognito ->
                // An entry shows up once per category, only keep one of each
                val entries = library.distinctBy { it.id }
                State(
                    isLoading = false,
                    incognito = incognito,
                    continueWatching = history
                        .distinctBy { it.animeId }
                        .take(ROW_LIMIT)
                        .toImmutableList(),
                    newEpisodes = entries
                        .filter { it.unseenCount > 0 }
                        .sortedByDescending { it.latestUpload }
                        .take(ROW_LIMIT)
                        .toImmutableList(),
                    recentlyAdded = entries
                        .sortedByDescending { it.anime.dateAdded }
                        .take(ROW_LIMIT)
                        .toImmutableList(),
                )
            }
                .collect { newState -> mutableState.update { newState } }
        }
    }

    suspend fun getEpisodeToResume(history: AnimeHistoryWithRelations): Episode? = withIOContext {
        getNextEpisodes.await(history.animeId, history.episodeId, onlyUnseen = false).firstOrNull()
    }

    fun toggleIncognito() {
        basePreferences.incognitoMode().toggle()
    }

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val incognito: Boolean = false,
        val continueWatching: ImmutableList<AnimeHistoryWithRelations> = persistentListOf(),
        val newEpisodes: ImmutableList<LibraryAnime> = persistentListOf(),
        val recentlyAdded: ImmutableList<LibraryAnime> = persistentListOf(),
    ) {
        val isEmpty: Boolean
            get() = continueWatching.isEmpty() && newEpisodes.isEmpty() && recentlyAdded.isEmpty()
    }
}

private const val ROW_LIMIT = 20
