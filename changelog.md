# Changelog

Le format suit [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/).

## [Non publié]

### Ajouté
- Écrans de réglages (bouton ⚙ de la liste) et « À propos » : reprise automatique au démarrage d'Android Auto (activée par défaut, appliquée par le service), lecture au branchement Bluetooth du véhicule (désactivée par défaut, mémorisée pour #36), thème système / clair / sombre, version et engagements sur les données locales ; textes en français et en anglais (#11).
- Gestion des interruptions audio : le guidage GPS baisse le volume à 20 % sans couper le flux, un appel met la radio en vraie pause (connexion au flux coupée) puis la relance au direct à la fin de l'appel, et le débranchement du casque ou la perte de la sortie audio met en pause ; la reprise se fait toujours au direct, sans différé (#10).
- Résilience réseau : reconnexion automatique du flux (silencieuse toutes les 2 s pendant 10 s, puis statut « Reconnexion en cours… » avec tentatives espacées de 5 à 10 s), relance immédiate au retour d'une connexion valide, tampon de lecture de 15 à 20 s (constantes dans `PlaybackBuffer`), aucune erreur affichée dans Android Auto, et flux jugé injoignable (erreur définitive ou échecs répétés réseau valide) avec message explicite et bouton « Station suivante » sur le téléphone (#9).
- Android Auto : stations en grille de grosses tuiles (logo + nom) dans l'ordre choisi, lancement en un toucher, boutons Suivant / Précédent du volant qui bouclent sur les stations, reprise automatique à la connexion si la radio jouait à la coupure (elle reste en pause sinon), commande vocale « Mets [station] » avec recherche tolérante aux accents et à la casse ; la réception de la requête vocale remplace l'exclusion lint `MissingIntentFilterForMediaSearch` (#8).
- Lecture en arrière-plan avec notification média (lecture / pause, station suivante / précédente sur toute la liste, y compris Android Auto) et mémorisation de la dernière station et de son état (en lecture / en pause), rechargée en pause au lancement ; le volume reste celui du système (#7).
- Édition, suppression et réorganisation des stations : boutons modifier (test de lecture redemandé seulement si l'URL change) et supprimer sur chaque ligne, glisser-déposer par la poignée « ≡ », ordre enregistré et repris par la liste Android Auto et le zapping, import / export de la liste au format .m3u (#6).
- Ajout d'une station par URL : bouton « + », saisie ou collage de l'URL, extraction du flux des playlists .m3u et .pls, flux MP3 / AAC / OGG / HLS, test de lecture obligatoire avant l'enregistrement avec message d'erreur clair, nom pré-rempli depuis l'en-tête ICY et modifiable, logo facultatif (#5).
- Écran principal avec la liste des stations (logo, nom, station en cours mise en évidence), mini-lecteur persistant (station, titre en cours, lecture / pause), modèle de station stocké localement avec « Algorythme Drum n Bass » pré-enregistrée et supprimable (appui long), lecture en direct au toucher ; interface Compose en français et anglais (#4).
- CI : tests unitaires JUnit, analyse de code (Android lint, ktlint, detekt) et scan de sécurité des dépendances (Trivy) avec rapports en artefacts, plus Dependabot pour Gradle et GitHub Actions (#17).
- Spécifications fonctionnelles v0.1 importées depuis Notion dans `docs/specifications.md` (#3).

### Modifié
- Identité visuelle « Affiche » : thèmes clair et sombre à angles droits, filets épais et accent jaune-vert fluo, polices Bricolage Grotesque et JetBrains Mono, pochettes générées (initiale géante sur aplat de couleur stable) pour les stations sans logo, logos sur plaque claire, lecteur plein écran ouvert depuis le mini-lecteur (titre ICY en bloc inversé), formulaire d'ajout / modification plein écran, mode « Modifier » pour éditer, supprimer et réordonner, import / export et « À propos » déplacés dans les réglages ; la pochette générée est aussi le visuel des stations sans logo dans Android Auto et la notification (#40).
- Migration de la chaîne d'outils : AGP 9.5.3 (Kotlin intégré), Kotlin 2.5.0 avec le plugin Gradle Compose Compiler, Compose BOM 2026.12.00, Media3 1.11.1, Coil 3, compileSdk 37.1 ; remplace la PR Dependabot #29 (#30).
- Le projet Android est extrait du workflow CI vers un projet Gradle versionné (wrapper 8.7, `.gitignore`, CI simplifiée à `./gradlew assembleDebug`) (#1).
- Questions ouvertes de la V1 tranchées : nom « AutoWebradio » et paquet `fr.korbier.autowebradio`, minSdk 26, interface en français et anglais, logos saisis à la main en V1 (automatiques en V2), dépôt privé sans licence, V3 différée, pile Kotlin/Media3/Compose (#2).
- L'application est renommée « AutoWebradio » et son paquet devient `fr.korbier.autowebradio` (`namespace`, `applicationId`, sources Kotlin, nom de l'artefact CI) (#14).
