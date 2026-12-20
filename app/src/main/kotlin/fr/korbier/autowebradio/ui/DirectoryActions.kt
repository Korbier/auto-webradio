package fr.korbier.autowebradio.ui

import fr.korbier.autowebradio.DirectoryFilters
import fr.korbier.autowebradio.DirectoryInfo
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.DirectoryTag
import fr.korbier.autowebradio.Lookup
import fr.korbier.autowebradio.SearchOutcome
import fr.korbier.autowebradio.SimilarResult
import fr.korbier.autowebradio.Station

/** Les requêtes à l'annuaire Radio Browser dont les écrans ont besoin. */
class DirectoryQueries(
    val search: suspend (String) -> SearchOutcome,
    /** Les styles de l'annuaire, du plus fourni au plus rare. */
    val tags: suspend () -> Lookup<List<DirectoryTag>>,
    /** Les stations qui portent tous les styles donnés, selon les filtres. */
    val searchByTags: suspend (List<String>, DirectoryFilters) -> SearchOutcome,
    /** Les radios proches d'une station de la liste (mêmes styles). */
    val similar: suspend (Station) -> Lookup<SimilarResult>,
    /** Les styles d'une station de la liste, retrouvée par son flux (une requête). */
    val tagsFor: suspend (Station) -> Lookup<DirectoryInfo>
)

/** Ce dont les écrans d'annuaire ont besoin : les requêtes, l'écoute d'essai et la mise en pause de la radio en cours. */
class DirectoryActions(
    val queries: DirectoryQueries,
    /** Comptabilise un clic auprès de l'annuaire (bonne pratique de Radio Browser) ; le résultat est facultatif. */
    val countClick: suspend (String) -> Unit,
    val preview: DirectoryPreview,
    val onPausePlayback: () -> Unit
)
