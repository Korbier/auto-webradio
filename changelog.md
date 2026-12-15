# Changelog

Le format suit [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/).

## [Non publié]

### Ajouté
- CI : tests unitaires JUnit, analyse de code (Android lint, ktlint, detekt) et scan de sécurité des dépendances (Trivy) avec rapports en artefacts, plus Dependabot pour Gradle et GitHub Actions (#17).
- Spécifications fonctionnelles v0.1 importées depuis Notion dans `docs/specifications.md` (#3).

### Modifié
- Le projet Android est extrait du workflow CI vers un projet Gradle versionné (wrapper 8.7, `.gitignore`, CI simplifiée à `./gradlew assembleDebug`) (#1).
- Questions ouvertes de la V1 tranchées : nom « AutoWebradio » et paquet `fr.korbier.autowebradio`, minSdk 26, interface en français et anglais, logos saisis à la main en V1 (automatiques en V2), dépôt privé sans licence, V3 différée, pile Kotlin/Media3/Compose (#2).
- L'application est renommée « AutoWebradio » et son paquet devient `fr.korbier.autowebradio` (`namespace`, `applicationId`, sources Kotlin, nom de l'artefact CI) (#14).
