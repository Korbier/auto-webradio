package fr.korbier.autowebradio.ui

import fr.korbier.autowebradio.DirectoryFilters
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.DirectoryTag
import fr.korbier.autowebradio.Lookup
import fr.korbier.autowebradio.SearchOutcome

/** Ce dont l'écran de recherche a besoin : l'annuaire, l'écoute d'essai et la mise en pause de la radio en cours. */
class DirectoryActions(
    val search: suspend (String) -> SearchOutcome,
    /** Les styles de l'annuaire, du plus fourni au plus rare. */
    val tags: suspend () -> Lookup<List<DirectoryTag>>,
    /** Les stations qui portent tous les styles donnés, selon les filtres. */
    val searchByTags: suspend (List<String>, DirectoryFilters) -> SearchOutcome,
    /** Comptabilise un clic auprès de l'annuaire (bonne pratique de Radio Browser) ; le résultat est facultatif. */
    val countClick: suspend (String) -> Unit,
    val preview: DirectoryPreview,
    val onPausePlayback: () -> Unit
)
