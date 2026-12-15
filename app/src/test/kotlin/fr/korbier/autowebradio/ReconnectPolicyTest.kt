package fr.korbier.autowebradio

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconnectPolicyTest {
    @Test
    fun `pendant les 10 premieres secondes on reessaie toutes les 2 s sans changer l'interface`() {
        assertEquals(2_000L, ReconnectPolicy.retryDelayMs(0, 0))
        assertEquals(2_000L, ReconnectPolicy.retryDelayMs(9_999, 0))
        assertEquals(NetworkStatus.OK, ReconnectPolicy.statusFor(9_999))
    }

    @Test
    fun `au dela de 10 s le statut devient reconnexion`() {
        assertEquals(NetworkStatus.RECONNECTING, ReconnectPolicy.statusFor(10_000))
    }

    @Test
    fun `les tentatives lentes s'espacent de 5 a 10 s`() {
        val delays = (0..8).map { ReconnectPolicy.retryDelayMs(30_000, it) }
        assertEquals(listOf(5_000L, 6_000L, 7_000L, 8_000L, 9_000L, 10_000L, 10_000L, 10_000L, 10_000L), delays)
    }

    @Test
    fun `une coupure reseau ou un serveur en panne se reessaie`() {
        assertEquals(ErrorKind.RETRYABLE, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, null))
        assertEquals(ErrorKind.RETRYABLE, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, null))
        assertEquals(ErrorKind.RETRYABLE, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 503))
        assertEquals(ErrorKind.RETRYABLE, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 429))
        assertEquals(ErrorKind.RETRYABLE, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, null))
        assertEquals(ErrorKind.RETRYABLE, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_UNSPECIFIED, null))
    }

    @Test
    fun `un flux introuvable ou illisible est definitif`() {
        assertEquals(ErrorKind.PERMANENT, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 404))
        assertEquals(ErrorKind.PERMANENT, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 403))
        assertEquals(ErrorKind.PERMANENT, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND, null))
        assertEquals(ErrorKind.PERMANENT, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED, null))
        assertEquals(ErrorKind.PERMANENT, ReconnectPolicy.classify(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED, null))
    }
}
