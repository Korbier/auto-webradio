package fr.korbier.autowebradio.ui

import androidx.compose.runtime.compositionLocalOf

/** Groupes déjà utilisés (proposés à la saisie) et groupe affiché dans la liste (pré-rempli à l'ajout). */
class GroupChoices(val known: List<String> = emptyList(), val current: String = "")

/** Groupes proposés aux formulaires d'ajout et de modification, sans passer par chaque écran intermédiaire. */
val LocalGroupChoices = compositionLocalOf { GroupChoices() }
