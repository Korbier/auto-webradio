# AutoWebradio
Web radio player for Android Auto.

## Compiler

Prérequis : JDK 17 et le SDK Android (API 34). Android Studio fournit les deux ;
sinon, indiquer le chemin du SDK via la variable `ANDROID_HOME` ou un fichier
`local.properties` (`sdk.dir=...`, non versionné).

```sh
./gradlew assembleDebug      # Windows : gradlew.bat assembleDebug
```

L'APK est produit dans `app/build/outputs/apk/debug/app-debug.apk`.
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
