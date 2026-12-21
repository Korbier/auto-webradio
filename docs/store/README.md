# Assets de présentation (store)

Préparés pour une éventuelle publication (V3, différée) ; rien n'est publié.

- `icon.svg` : source de l'icône « Cadran » (mêmes tracés que `app/src/main/res/drawable/ic_launcher_*.xml`).
- `icon-512.png` : icône 512×512 sans masque (Google Play applique son propre arrondi).
- `feature-graphic-1024x500.png` : idée de visuel de présentation (1024×500), identité « Affiche ».

Captures d'écran et textes de fiche restent à produire après des essais sur appareil.

## Conformité Google Play (#114)

- Fiche : dire que l'appli est livrée **sans aucune station** et ne lit que les flux de l'utilisateur ou ceux qu'il choisit dans l'annuaire Radio Browser (service tiers communautaire, non affilié, filtré pour les contenus adultes).
- Captures : stations fictives uniquement (voir `ScreenshotsTest`), jamais de nom ni de logo de vraie radio ; pas de mise en avant de stations de l'annuaire dans le marketing.
- Instructions d'accès pour l'examinateur (Play Console) : au premier lancement la liste est vide ; toucher « Rechercher une station » (écran d'accueil ou bouton 🔍), chercher un nom, toucher ▶ pour l'écoute d'essai, puis « + » pour l'ajouter ; ou saisir une URL de flux libre de droits (à renseigner). Android Auto n'affiche des stations qu'une fois ajoutées sur le téléphone.
