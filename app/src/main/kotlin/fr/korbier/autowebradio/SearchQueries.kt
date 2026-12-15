package fr.korbier.autowebradio

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Délai d'attente après la dernière frappe avant d'interroger l'annuaire. */
const val SEARCH_DEBOUNCE_MS = 400L

/**
 * Transforme les frappes en requêtes à envoyer : texte nettoyé, requête vide (immédiate, pour effacer les résultats)
 * quand il est trop court, sinon attente de [debounceMs] sans frappe et jamais deux fois la même requête de suite.
 */
@OptIn(FlowPreview::class)
fun Flow<String>.searchQueries(debounceMs: Long = SEARCH_DEBOUNCE_MS): Flow<String> = this
    .map { it.trim().let { text -> if (text.length < RadioBrowserQuery.MIN_LENGTH) "" else text } }
    .distinctUntilChanged()
    .debounce { if (it.isEmpty()) 0L else debounceMs }
    .distinctUntilChanged()
