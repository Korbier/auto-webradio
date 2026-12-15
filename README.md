# AutoWebradio

[![CI](https://github.com/Korbier/auto-webradio/actions/workflows/build.yml/badge.svg)](https://github.com/Korbier/auto-webradio/actions/workflows/build.yml)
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

*Captures réelles des écrans de l'application, rendues sur ordinateur par les
tests (voir [Régénérer les captures](#régénérer-les-captures)) ; elles montrent
des stations d'exemple. Le thème clair est aussi disponible
([capture](docs/screenshots/liste-clair.png)).*

## Fonctionnalités

- **Stations de votre choix** : ajout par URL de flux (MP3, AAC, OGG, HLS) ou de
  playlist `.m3u` / `.pls`, avec test de lecture avant l'enregistrement.
- **Recherche dans l'annuaire [Radio Browser](https://www.radio-browser.info/)**
  (bouton 🔍) : écoute d'essai, puis ajout en un geste.
- **Liste maîtrisée** : modification, suppression, réorganisation par
  glisser-déposer, import / export au format `.m3u`.
- **Lecture en arrière-plan** avec notification média (lecture / pause,
  station précédente / suivante) ; reprise de la dernière station.
- **Résilience réseau** : reconnexion automatique du flux, tampon de 15 à 20 s,
  messages clairs si un flux est injoignable.
- **Interruptions gérées** : le guidage GPS baisse le volume, un appel met la
  radio en pause, le débranchement du casque aussi.
- **Android Auto** : grille de grosses tuiles, boutons du volant,
  commande vocale « Mets [station] », reprise automatique à la connexion.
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
   Le fichier `SHA256SUMS.txt` permet de vérifier l'intégrité du téléchargement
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

### Régénérer les captures

Les captures de `docs/screenshots/` sont produites par `ScreenshotsTest`
(Robolectric, sans émulateur), désactivé par défaut :

```sh
SCREENSHOTS_DIR=$PWD/docs/screenshots ./gradlew testDebugUnitTest --tests '*ScreenshotsTest'
```

## Publier une version

Un tag `X.Y.Z` poussé sur le dépôt déclenche `.github/workflows/release.yml` :
il compile l'APK **signé**, vérifie que le tag correspond à `versionName`,
et crée la Release GitHub (APK + `SHA256SUMS.txt`) avec les notes tirées de la
section correspondante de `changelog.md`.

Mise en place unique de la signature :

```sh
keytool -genkeypair -v -keystore autowebradio-release.jks -alias autowebradio \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 autowebradio-release.jks   # valeur du premier secret
```

Dans *Settings → Secrets and variables → Actions* du dépôt, créer :
`AUTOWEBRADIO_KEYSTORE_BASE64` (sortie de `base64`), `AUTOWEBRADIO_KEYSTORE_PASSWORD`,
`AUTOWEBRADIO_KEY_ALIAS` (`autowebradio`) et `AUTOWEBRADIO_KEY_PASSWORD`.
**Conservez le fichier `.jks` et ses mots de passe en lieu sûr** : sans eux, les
versions suivantes ne pourront plus s'installer par-dessus celles déjà
installées. Ne les ajoutez jamais au dépôt.

## Organisation du dépôt

| Chemin | Contenu |
|---|---|
| `app/src/main/kotlin/fr/korbier/autowebradio/` | Code de l'application (service de lecture, stockage, Radio Browser…) |
| `app/src/main/kotlin/.../ui/` | Écrans Compose et identité visuelle « Affiche » |
| `app/src/test/` | Tests unitaires et générateur de captures |
| `docs/specifications.md` | Spécifications fonctionnelles |
| `docs/store/`, `docs/licences/`, `docs/screenshots/` | Visuels de présentation, licences des polices, captures du README |
| `.github/workflows/` | CI (`build.yml`) et publication (`release.yml`) |
| `config/detekt/` | Configuration de detekt |
| `changelog.md` | Journal des modifications ([Keep a Changelog](https://keepachangelog.com/fr/1.1.0/)) |

## Intégration continue

La CI GitHub Actions (`.github/workflows/build.yml`) s'exécute sur chaque pull
request et chaque push sur `main`. Quatre jobs indépendants :

| Job | Commande locale | Rapport (artefact) |
|---|---|---|
| Build APK | `./gradlew assembleDebug` | `AutoWebradio-apk` |
| Tests unitaires (JUnit) | `./gradlew testDebugUnitTest` | `rapport-tests-unitaires` |
| Qualité du code | `./gradlew lintDebug ktlintCheck detekt` | `rapports-qualite` |
| Sécurité des dépendances (Trivy) | voir ci-dessous | `rapport-trivy` |

- **Qualité** : Android lint, ktlint (style `android_studio`, voir `.editorconfig`)
  et detekt (`config/detekt/detekt.yml`). Toute erreur fait échouer le build.
  `./gradlew ktlintFormat` corrige automatiquement le formatage.
- **Sécurité** : le job génère le verrouillage Gradle
  (`./gradlew :app:dependencies --write-locks`) puis lance Trivy en mode
  système de fichiers ; une vulnérabilité HIGH ou CRITICAL (avec correctif
  disponible) fait échouer le build.
- **Dependabot** (`.github/dependabot.yml`) propose chaque semaine les mises à
  jour Gradle et GitHub Actions.
- Les actions sont épinglées en version exacte (Trivy par SHA de commit, suite à une attaque de la chaîne d'approvisionnement connue sur ses anciens tags) ; Dependabot les met à jour.
- Piste ultérieure, optionnelle : SonarCloud (nécessite un compte et un jeton).

## Licence et crédits

Code publié sous [licence MIT](LICENSE). Les polices Bricolage Grotesque et
JetBrains Mono sont sous SIL Open Font License (voir `docs/licences/`).

Le catalogue de stations de la recherche provient de
[Radio Browser](https://www.radio-browser.info/), base communautaire ouverte ;
AutoWebradio n'est affilié ni à Radio Browser ni à Google. Android Auto est une
marque de Google LLC.
