package fr.korbier.autowebradio.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.StationGroups

/** Pages (un groupe chacune) de la liste, page affichée, et position de défilement de chaque page. */
internal class GroupNavigation(
    val pages: List<String>,
    val pager: PagerState,
    private val scrollStates: MutableMap<String, LazyListState>
) {
    /** Faux quand il n'y a rien à balayer : la liste s'affiche alors d'un bloc. */
    val grouped: Boolean get() = pages.size > 1

    /** Groupe affiché ; vide quand la liste n'est pas groupée ou que la page est « sans groupe ». */
    val currentGroup: String get() = if (grouped) pages.getOrElse(pager.currentPage) { "" } else pages.firstOrNull().orEmpty()

    /** Groupes à proposer à la saisie, et groupe affiché (celui que reçoit une station ajoutée à la main). */
    val choices: GroupChoices get() = GroupChoices(pages.filter { it.isNotEmpty() }, currentGroup)

    /** État de défilement de la page [group], conservé quand un écran recouvre la liste. */
    fun listState(group: String): LazyListState = scrollStates.getOrPut(group) { LazyListState() }
}

@Composable
internal fun rememberGroupNavigation(stations: List<Station>, actions: GroupActions): GroupNavigation {
    val pages = StationGroups.pages(stations)
    val pager = rememberPagerState(initialPage = pages.indexOf(actions.last).coerceAtLeast(0)) { pages.size.coerceAtLeast(1) }
    val scrollStates = remember { mutableMapOf<String, LazyListState>() }
    val navigation = GroupNavigation(pages, pager, scrollStates)
    // Le dernier groupe vu est mémorisé pour rouvrir l'application sur le même.
    LaunchedEffect(navigation.currentGroup, navigation.grouped) { if (navigation.grouped) actions.onViewed(navigation.currentGroup) }
    return navigation
}
