package fr.korbier.autowebradio

/** Extrait d'un article Wikipédia (texte CC BY-SA 4.0 : à citer avec son lien). */
data class ArtistBio(val text: String, val pageUrl: String, val lang: String)

/**
 * Fiche d'un artiste : l'article Wikipédia qui lui correspond (texte CC BY-SA, attribution affichée), avec la courte
 * description de l'article quand il y en a une (« groupe de musique français »).
 */
data class ArtistInfo(val name: String, val description: String?, val bio: ArtistBio)

/** Source des fiches d'artistes, appelée à la demande depuis l'écran du lecteur. */
fun interface ArtistInfoSource {
    /** Fiche de [artist] ; [Lookup.Found] avec null quand aucun article d'artiste n'a été trouvé. */
    suspend fun lookup(artist: String): Lookup<ArtistInfo?>
}
