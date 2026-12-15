package fr.korbier.autowebradio

/** Reprise automatique à la connexion d'Android Auto (AA-04). */
object AutoResume {
    /** Paquet de l'application Android Auto (hôte) qui se connecte à la session média. */
    const val ANDROID_AUTO_PACKAGE = "com.google.android.projection.gearhead"

    /**
     * Vrai si la radio doit repartir : c'est Android Auto qui se connecte, la lecture était en cours à la
     * dernière coupure, elle ne joue pas déjà, et la reprise automatique est activée (par défaut).
     * Si la radio était en pause, elle le reste.
     */
    fun shouldResume(controllerPackage: String, last: LastPlayback?, alreadyPlaying: Boolean, enabled: Boolean = true): Boolean =
        enabled && !alreadyPlaying && controllerPackage == ANDROID_AUTO_PACKAGE && last?.wasPlaying == true
}
