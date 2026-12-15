package fr.korbier.autowebradio

/** État de lecture tel que l'écran le voit (reflet du lecteur du service). */
data class PlaybackUiState(
    val stationId: String? = null,
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val network: NetworkStatus = NetworkStatus.OK,
    /** Échéance de la minuterie d'endormissement (horloge `SystemClock.elapsedRealtime`), null si aucune. */
    val sleepEndsAtMs: Long? = null
)

/**
 * Titre en cours d'un flux. ExoPlayer republie le nom de la station tant que le flux ne fournit
 * pas de titre (ICY) : dans ce cas, il n'y a pas de titre à afficher en plus du nom.
 */
fun trackTitle(stationName: String, mediaTitle: String?): String? =
    mediaTitle?.trim()?.takeIf { title -> title != stationName && title.any { it.isLetterOrDigit() } }

private val TITLE_SEPARATORS = listOf(" — ", " – ", " - ")

/** Sépare un titre ICY « Artiste - Titre » en (artiste, titre) ; sans séparateur, tout est le titre. */
fun splitTrackTitle(title: String): Pair<String?, String> {
    val found = TITLE_SEPARATORS.map { title.indexOf(it) to it }.filter { it.first > 0 }.minByOrNull { it.first }
        ?: return null to title
    val artist = title.substring(0, found.first).trim()
    val track = title.substring(found.first + found.second.length).trim()
    return if (artist.isEmpty() || track.isEmpty()) null to title else artist to track
}

/** Morceau en cours : l'artiste n'est connu que si le titre ICY était analysable. */
data class TrackInfo(val artist: String?, val title: String) {
    /** Les deux champs sur une seule ligne (mini-lecteur, sous-titre). */
    fun oneLine(): String = if (artist == null) title else "$artist — $title"
}

/** Analyse un titre ICY brut : null (rien à afficher en plus du nom de la station) s'il est vide, absurde ou égal au nom. */
fun parseTrack(stationName: String, rawTitle: String?): TrackInfo? =
    trackTitle(stationName, rawTitle)?.let { splitTrackTitle(it).let { (artist, title) -> TrackInfo(artist, title) } }

/**
 * Morceau lu par l'écran. Le service publie déjà artiste et titre séparés (le nom de la station sert d'artiste quand le
 * titre ICY n'a pas pu être analysé) ; sans artiste utilisable, le titre est analysé ici.
 */
fun PlaybackUiState.track(stationName: String): TrackInfo? {
    val title = trackTitle(stationName, mediaTitle) ?: return null
    val artist = mediaArtist?.trim()?.takeIf { it.isNotEmpty() && it != stationName }
    return if (artist != null) TrackInfo(artist, title) else parseTrack(stationName, title)
}
