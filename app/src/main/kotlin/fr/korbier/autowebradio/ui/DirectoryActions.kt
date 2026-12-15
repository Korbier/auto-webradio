package fr.korbier.autowebradio.ui

import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.SearchOutcome

/** Ce dont l'écran de recherche a besoin : l'annuaire, l'écoute d'essai et la mise en pause de la radio en cours. */
class DirectoryActions(
    val search: suspend (String) -> SearchOutcome,
    /** Comptabilise un clic auprès de l'annuaire (bonne pratique de Radio Browser) ; le résultat est facultatif. */
    val countClick: suspend (String) -> Unit,
    val preview: DirectoryPreview,
    val onPausePlayback: () -> Unit
)
