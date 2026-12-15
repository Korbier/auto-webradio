package fr.korbier.autowebradio

import androidx.media3.common.PlaybackException

/** Situation réseau du flux, telle que l'écran du téléphone la voit (RE-01, RE-02, RE-06). */
enum class NetworkStatus {
    /** Lecture normale, ou coupure encore silencieuse (moins de 10 s). */
    OK,

    /** Coupure de plus de 10 s : statut neutre « Reconnexion en cours… ». */
    RECONNECTING,

    /** Flux définitivement injoignable : message explicite et possibilité de changer de station. */
    UNREACHABLE
}

/** Un échec de lecture se réessaie, sauf s'il est certain que le flux ne reviendra pas. */
enum class ErrorKind { RETRYABLE, PERMANENT }

/** Constantes et règles de reconnexion (RE-01 à RE-06), faciles à ajuster après des essais sur route. */
object ReconnectPolicy {
    /** Durée de coupure pendant laquelle l'interface ne change pas (RE-01). */
    const val SILENT_WINDOW_MS = 10_000L

    /** Intervalle entre deux tentatives pendant la fenêtre silencieuse (RE-01). */
    const val SILENT_RETRY_MS = 2_000L

    /** Intervalle de départ, puis plafond, des tentatives au-delà de la fenêtre silencieuse (RE-02). */
    const val SLOW_RETRY_MIN_MS = 5_000L
    const val SLOW_RETRY_MAX_MS = 10_000L
    const val SLOW_RETRY_STEP_MS = 1_000L

    /** Échecs consécutifs, réseau pourtant valide, avant de déclarer le flux injoignable (RE-06). */
    const val MAX_FAILURES_WITH_NETWORK = 6

    /** Statut à afficher après [outageMs] de coupure. */
    fun statusFor(outageMs: Long): NetworkStatus = if (outageMs < SILENT_WINDOW_MS) NetworkStatus.OK else NetworkStatus.RECONNECTING

    /**
     * Délai avant la prochaine tentative : 2 s pendant les 10 premières secondes, puis 5 s augmentant
     * d'une seconde par tentative jusqu'à 10 s.
     */
    fun retryDelayMs(outageMs: Long, slowAttempts: Int): Long = if (outageMs < SILENT_WINDOW_MS) {
        SILENT_RETRY_MS
    } else {
        (SLOW_RETRY_MIN_MS + SLOW_RETRY_STEP_MS * slowAttempts).coerceAtMost(SLOW_RETRY_MAX_MS)
    }

    /**
     * Les erreurs réseau (coupure, délai dépassé, 5xx, 408, 429) se réessaient ; un flux introuvable,
     * refusé (autre 4xx), illisible ou en clair interdit ne reviendra pas tout seul.
     */
    fun classify(errorCode: Int, httpStatus: Int?): ErrorKind = when {
        errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> classifyHttp(httpStatus)
        errorCode in PERMANENT_CODES -> ErrorKind.PERMANENT
        errorCode in PARSING_ERRORS || errorCode in DECODING_ERRORS -> ErrorKind.PERMANENT
        else -> ErrorKind.RETRYABLE
    }

    private fun classifyHttp(status: Int?): ErrorKind = when {
        status == null -> ErrorKind.RETRYABLE
        status in RETRYABLE_CLIENT_STATUSES -> ErrorKind.RETRYABLE
        status in HTTP_CLIENT_ERRORS -> ErrorKind.PERMANENT
        else -> ErrorKind.RETRYABLE
    }

    private val RETRYABLE_CLIENT_STATUSES = setOf(408, 429)
    private val HTTP_CLIENT_ERRORS = 400..499
    private val PERMANENT_CODES = setOf(
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
        PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED
    )
    private val PARSING_ERRORS =
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED..PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED
    private val DECODING_ERRORS =
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED..PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
}
