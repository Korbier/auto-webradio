package fr.korbier.autowebradio.ui

import fr.korbier.autowebradio.SearchOutcome

/** État de la recherche affiché sous le champ. */
internal sealed interface SearchUi {
    data object Idle : SearchUi

    data object Loading : SearchUi

    data class Done(val outcome: SearchOutcome) : SearchUi
}
