package fr.korbier.autowebradio

/** Nature d'un artiste selon MusicBrainz. */
enum class ArtistKind { PERSON, GROUP, OTHER }

/** Extrait d'un article Wikipédia (texte CC BY-SA 4.0 : à citer avec son lien). */
data class ArtistBio(val text: String, val pageUrl: String, val lang: String)

/**
 * Fiche d'un artiste. Seules des données libres d'usage commercial y figurent : champs de base de MusicBrainz (CC0)
 * et extrait de Wikipédia (CC BY-SA, attribution affichée). Les tags, genres et notes de MusicBrainz (CC BY-NC-SA)
 * sont volontairement absents.
 */
data class ArtistInfo(
    val name: String,
    val kind: ArtistKind?,
    /** Zone d'origine (pays, ville…), telle que nommée par MusicBrainz. */
    val area: String?,
    /** Début d'activité ou naissance (ex. « 1971 » ou « 1971-03-02 »). */
    val begin: String?,
    /** Fin d'activité ou décès ; null si l'artiste est encore actif ou si la date est inconnue. */
    val end: String?,
    val bio: ArtistBio?
)

/** Source des fiches d'artistes, appelée à la demande depuis l'écran du lecteur. */
fun interface ArtistInfoSource {
    /** Fiche de [artist] ; [Lookup.Found] avec null quand MusicBrainz ne le connaît pas. */
    suspend fun lookup(artist: String): Lookup<ArtistInfo?>
}
