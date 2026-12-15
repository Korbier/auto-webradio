# auto-webradio
Web radio player for Android Auto.

## Compiler

Prérequis : JDK 17 et le SDK Android (API 34). Android Studio fournit les deux ;
sinon, indiquer le chemin du SDK via la variable `ANDROID_HOME` ou un fichier
`local.properties` (`sdk.dir=...`, non versionné).

```sh
./gradlew assembleDebug      # Windows : gradlew.bat assembleDebug
```

L'APK est produit dans `app/build/outputs/apk/debug/app-debug.apk`.
La CI GitHub Actions compile le même projet à chaque push sur `main` et sur les
pull requests, et publie l'APK en artefact.
