package fr.korbier.autowebradio

/** État de lecture tel que l'écran le voit (reflet du lecteur du service). */
data class PlaybackUiState(
    val stationId: String? = null,
    val mediaTitle: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val network: NetworkStatus = NetworkStatus.OK
)

/**
 * Titre en cours d'un flux. ExoPlayer republie le nom de la station tant que le flux ne fournit
 * pas de titre (ICY) : dans ce cas, il n'y a pas de titre à afficher en plus du nom.
 */
fun trackTitle(stationName: String, mediaTitle: String?): String? = mediaTitle?.trim()?.takeIf { it.isNotEmpty() && it != stationName }
