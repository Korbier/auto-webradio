# AutoWebradio

[![Dernière version](https://img.shields.io/github/v/release/Korbier/auto-webradio?label=version)](https://github.com/Korbier/auto-webradio/releases/latest)
[![Licence MIT](https://img.shields.io/badge/licence-MIT-blue.svg)](LICENSE)

**[⬇ Télécharger l'APK de la dernière version](https://github.com/Korbier/auto-webradio/releases/latest)**

AutoWebradio est un lecteur de web radios minimaliste pour Android, utilisable
seul sur le téléphone **et dans Android Auto**. Vous choisissez vos stations,
elles se lancent en un toucher : pas de compte, pas de publicité, pas de serveur
à nous, aucune donnée collectée.

<p>
  <img src="docs/screenshots/liste.png" alt="Liste des stations et mini-lecteur (thème sombre)" width="240">
  <img src="docs/screenshots/lecteur.png" alt="Lecteur plein écran avec le titre en cours" width="240">
  <img src="docs/screenshots/reglages.png" alt="Réglages" width="240">
</p>

*Captures des écrans de l'application, avec des stations d'exemple. Le thème
clair est aussi disponible ([capture](docs/screenshots/liste-clair.png)).*

### Les nouveautés en images

<p>
  <img src="docs/screenshots/recherche.png" alt="Recherche d'une station par nom dans Radio Browser" width="200">
  <img src="docs/screenshots/explorer.png" alt="Exploration par style" width="200">
  <img src="docs/screenshots/similaires.png" alt="Radios similaires" width="200">
  <img src="docs/screenshots/raccourci.png" alt="Appui long : raccourci d'accueil et radios similaires" width="200">
</p>
<p>
  <img src="docs/screenshots/minuterie.png" alt="Minuterie d'endormissement dans le lecteur" width="200">
  <img src="docs/screenshots/bluetooth.png" alt="Réglage de lecture au branchement Bluetooth, plusieurs appareils" width="200">
</p>

*De gauche à droite : recherche par nom, exploration par style, radios
similaires, appui long sur une station, minuterie, lecture au branchement
Bluetooth.*

## Fonctionnalités

- **Stations de votre choix** : ajout par URL de flux (MP3, AAC, OGG, HLS) ou de
  playlist `.m3u` / `.pls`, avec test de lecture avant l'enregistrement.
- **Rechercher une station** dans l'annuaire
  [Radio Browser](https://www.radio-browser.info/) (bouton 🔍) : écoute d'essai,
  puis ajout en un geste.
- **Explorer par style** : sur l'écran « Rechercher une station », deux onglets
  « Nom » et « Style » permettent de basculer librement d'un mode à l'autre (chacun
  garde sa recherche). L'onglet « Style » liste les styles de Radio Browser par popularité ; choisissez-en un à trois,
  filtrez au besoin par pays et par langue, et obtenez les stations qui portent
  tous les styles choisis (écoute d'essai et ajout en un geste).
- **Radios similaires** : un appui long sur une station de votre liste propose
  de la retrouver dans Radio Browser et de lister celles qui partagent le plus
  de styles avec elle, classées par styles communs puis par popularité.
- **Infos sur l'artiste** : quand le flux annonce un artiste, le lecteur propose une fiche
  (type, origine, années d'activité depuis [MusicBrainz](https://musicbrainz.org/), extrait de
  [Wikipédia](https://www.wikipedia.org/) sous CC BY-SA). Une seule demande, à l'ouverture de la fiche.
- **Liste maîtrisée** : modification, suppression, réorganisation par
  glisser-déposer, import / export au format `.m3u`.
- **Raccourci d'accueil** : un appui long sur n'importe quelle station propose
  aussi de créer un raccourci d'écran d'accueil qui ouvre l'application et lance
  directement cette station ; il est désactivé si la station est supprimée.
- **Plusieurs qualités par station** : une station peut avoir plusieurs flux
  (« Haute », « Basse »…), présentés en blocs dans le formulaire et testés
  chacun ; le lecteur propose un sélecteur de qualité, mémorisé par station,
  et un repli si le flux choisi est abandonné. La recherche propose
  les variantes de même nom.
- **Artiste et titre séparés** : le titre diffusé par la radio est affiché en
  deux lignes dans le lecteur, la notification et Android Auto.
- **Minuterie d'endormissement** (15, 30 ou 60 min) : compte à rebours visible,
  annulable, avec fondu avant l'arrêt.
- **Lecteur sur un seul écran**, sans défilement même sur un petit écran ; le
  nom d'une station trop longue défile.
- **Lecture en arrière-plan** avec notification média (lecture / pause,
  station précédente / suivante) ; reprise de la dernière station.
- **Résilience réseau** : reconnexion automatique du flux, tampon de 15 à 20 s,
  messages clairs si un flux est injoignable.
- **Interruptions gérées** : le guidage GPS baisse le volume, un appel met la
  radio en pause, le débranchement du casque aussi.
- **Lecture au branchement Bluetooth** (réglage désactivé par défaut, indépendant
  d'Android Auto) : on coche un ou plusieurs appareils déjà appairés (voiture,
  enceinte, casque…) et la lecture repart quand le téléphone s'y connecte. Chaque
  appareil peut avoir sa radio ; sans radio associée, la dernière écoutée repart,
  même si elle était en pause. Nécessite l'autorisation « appareils à proximité ».
- **Android Auto** : radios en liste (pochette + nom), boutons du volant,
  commande vocale « Mets [station] » ; si la radio jouait à la dernière
  déconnexion, elle repart à la connexion à Android Auto (réglage « reprise
  automatique », activé par défaut).
- Interface en **français et anglais**, thèmes clair et sombre.

## Android Auto

L'application apparaît dans la liste des applications multimédia d'Android Auto
(écran de la voiture ou application Android Auto sur le téléphone). Les stations
sont affichées dans l'ordre choisi sur le téléphone ; l'ajout et la
modification de stations se font **sur le téléphone**, pas dans la voiture.

> **Important** : Android Auto n'affiche les applications installées hors du
> Play Store qu'après avoir activé les sources inconnues (voir ci-dessous).

## Installer l'application sur le téléphone

Prérequis : Android 8.0 (API 26) ou plus récent.

1. Téléchargez `AutoWebradio-<version>.apk` depuis la
   [dernière release](https://github.com/Korbier/auto-webradio/releases/latest).
   Le fichier `SHA256SUMS.txt` (qui couvre aussi le bundle `.aab`, réservé à
   Google Play) permet de vérifier l'intégrité du téléchargement
   (`sha256sum -c SHA256SUMS.txt`).
2. Ouvrez le fichier sur le téléphone et autorisez votre navigateur ou
   gestionnaire de fichiers à installer des applications inconnues quand
   Android le demande, puis installez.
3. Pour **Android Auto**, activez les sources inconnues :
   1. Ouvrez *Paramètres → Android Auto* (ou l'application Android Auto) et
      appuyez une dizaine de fois sur « Version » en bas de l'écran pour activer
      le mode développeur.
   2. Menu ⋮ → **Paramètres pour les développeurs**.
   3. Cochez **Sources inconnues**.
   4. Reconnectez le téléphone à la voiture : AutoWebradio apparaît parmi les
      applications multimédia.

Les mises à jour s'installent par-dessus la version précédente (même clé de
signature) ; vos stations sont conservées.

## Compiler depuis les sources

Prérequis : JDK 17 et le SDK Android (API 37.1). Android Studio fournit les deux ;
sinon, indiquer le chemin du SDK via la variable `ANDROID_HOME` ou un fichier
`local.properties` (`sdk.dir=...`, non versionné).

```sh
./gradlew assembleDebug      # Windows : gradlew.bat assembleDebug
```

L'APK est produit dans `app/build/outputs/apk/debug/app-debug.apk`. Pile
technique : Kotlin 2.5, Jetpack Compose, AndroidX Media3, Coil ; minSdk 26.

## Organisation du dépôt

| Chemin | Contenu |
|---|---|
| `app/src/main/kotlin/fr/korbier/autowebradio/` | Code de l'application (service de lecture, stockage, Radio Browser…) |
| `app/src/main/kotlin/.../ui/` | Écrans Compose et identité visuelle « Affiche » |
| `app/src/test/` | Tests unitaires et générateur de captures |
| `docs/specifications.md` | Spécifications fonctionnelles |
| `docs/store/`, `docs/licences/`, `docs/screenshots/` | Visuels de présentation, licences des polices, captures du README |
| `.github/workflows/` | Publication des versions (`release.yml`) |
| `changelog.md` | Journal des modifications ([Keep a Changelog](https://keepachangelog.com/fr/1.1.0/)) |

## Licence et crédits

Code publié sous [licence MIT](LICENSE). Les polices Bricolage Grotesque et
JetBrains Mono sont sous SIL Open Font License (voir `docs/licences/`).

Le catalogue de stations de la recherche provient de
[Radio Browser](https://www.radio-browser.info/), base communautaire ouverte ;
Les fiches d'artistes viennent de MusicBrainz et Wikidata (CC0) et de
Wikipédia (extraits CC BY-SA 4.0). AutoWebradio n'est affilié ni à Radio Browser, MusicBrainz, Wikimedia ni à Google. Android Auto est une
marque de Google LLC.
