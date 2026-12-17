package eu.kanade.tachiyomi.ui.tv

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.TabOptions
import eu.kanade.presentation.tv.TvHomeScreen
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchScreen
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.home.HomeScreen
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.coroutines.launch
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

data object TvHomeTab : Tab {

    override val options: TabOptions
        @Composable
        get() = TabOptions(
            index = 0u,
            title = stringResource(AYMR.strings.tv_home),
            icon = rememberVectorPainter(Icons.Outlined.Home),
        )

    override suspend fun onReselect(navigator: Navigator) {
        navigator.push(GlobalAnimeSearchScreen())
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val screenModel = rememberScreenModel { TvHomeScreenModel() }
        val state by screenModel.state.collectAsState()

        TvHomeScreen(
            state = state,
            onClickResume = { history ->
                scope.launch {
                    val episode = screenModel.getEpisodeToResume(history)
                    if (episode == null) {
                        navigator.push(AnimeScreen(history.animeId))
                    } else {
                        MainActivity.startPlayerActivity(
                            context = context,
                            animeId = episode.animeId,
                            episodeId = episode.id,
                            extPlayer = Injekt.get<PlayerPreferences>().alwaysUseExternalPlayer().get(),
                        )
                    }
                }
            },
            onClickAnime = { navigator.push(AnimeScreen(it)) },
            onClickSearch = { navigator.push(GlobalAnimeSearchScreen()) },
            onClickBrowse = { scope.launch { HomeScreen.openTab(HomeScreen.Tab.Browse()) } },
            onToggleIncognito = screenModel::toggleIncognito,
        )

        LaunchedEffect(state.isLoading) {
            if (!state.isLoading) {
                (context as? MainActivity)?.ready = true
            }
        }
    }
}
