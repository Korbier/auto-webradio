# Changelog

Le format suit [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/).

## [Non publié]

## [1.5.1] - 2027-01-01

### Sécurité
- L'adresse d'un flux qui contient des identifiants ou des paramètres (jeton d'accès), ou qui désigne un serveur du réseau local, n'est plus envoyée à Radio Browser pour chercher tags et logo ; `docs/privacy.md` décrit désormais cette recherche automatique.
- Une playlist `.pls` au numéro d'entrée démesuré ne fait plus planter l'appli au test du flux.
- Un tag piégé (fichier `.m3u` ou annuaire) ne peut plus remplacer le site web affiché sur le lecteur ; seule une adresse http(s) s'ouvre.

### Corrigé
- Lecture des flux HLS (`.m3u8`) : le module HLS de Media3 manquait, d'où un plantage (`ClassNotFoundException: HlsMediaSource$Factory`) à la sélection d'une radio comme Tune Tribe Radio.

### Modifié
- Conformité Google Play (#114) : l'appli ne fournit plus aucune station (la station « Algorythme Drum n Bass » du premier lancement est retirée) ; la liste vide affiche un écran d'accueil qui propose en grand la recherche dans l'annuaire ou la saisie à la main ; les captures du dépôt n'utilisent plus que des stations fictives.

### Ajouté
- Filtre des contenus pour adultes de l'annuaire Radio Browser (#114) : les stations et styles dont un tag ou le nom est réservé aux adultes sont masqués de la recherche, de l'exploration par style et des radios similaires ; la mention figure dans l'aide, dans À propos > Licences, dans `docs/privacy.md` (qui précise aussi les conditions d'utilisation), le README et le NOTICE. Les stations ajoutées par l'utilisateur ne sont jamais filtrées.
- Version 1.5.1 (`versionName`, `versionCode` 10501).

## [1.5.0] - 2026-12-20

### Ajouté
- Réglage Bluetooth : la radio associée à un appareil peut aussi être « Une radio au hasard » ou « Une radio au hasard parmi les favoris » (sans favori, tirage dans toute la liste ; la dernière radio écoutée est évitée) ; les réglages déjà enregistrés restent valables.
- Un écran d'aide décrit l'interface (écoute, ajout, appui long, mode Modifier, tags et favoris, lecteur, réglages, Android Auto) ; il s'ouvre par un bouton « ? » à côté du bouton de réglages.
- Le logo d'une radio est récupéré en même temps que ses tags (même réponse de Radio Browser, sans requête de plus), à l'import comme à l'ajout, sauf si la radio a déjà un logo saisi ; la pochette générée reste en repli.
- Le lecteur affiche une fiche de la radio (pays, langue, format et débit, popularité, site web cliquable), récupérée avec les tags dans la même réponse de Radio Browser ; les radios déjà présentes sont complétées peu à peu (12 par lancement).
- Notifications d'importation des tags : « Importation des tags pour les stations x, y, z… » pendant la passe, puis « Tags importés » ; un interrupteur de l'écran de paramètres les active ou les coupe.
- Favoris (#138) : « Ajouter aux favoris » / « Retirer des favoris » dans le dialogue d'appui long (avec le raccourci et les radios similaires), étoile sur les lignes favorites, et bouton étoile à deux positions à côté du bouton de tags pour n'afficher que les favoris (combinable avec le filtre de tags et avec la radio au hasard). Stockage rétrocompatible.
- Les tags du sélecteur sont triés par ordre alphabétique.
- Le sélecteur de tags a un bouton « Effacer la sélection » toujours visible (grisé sans sélection).
- Filtre de la liste par tags (#136) : une barre sous l'en-tête propose un sélecteur multi-choix parmi les tags existants des radios de l'appli (pas de saisie libre), affiche les tags choisis (toucher un tag le retire) et un bouton « radio au hasard » parmi les radios filtrées. Les tags Radio Browser sont conservés à l'ajout depuis l'annuaire ; pour les autres stations (import .m3u, saisie), l'appli les demande à Radio Browser avec parcimonie (12 stations au plus par lancement, une requête toutes les 3 s, un seul essai par station, résultat mémorisé). Le stockage reste compatible avec les anciennes données, et l'export/import .m3u transporte les tags (`group-title`).

### Modifié
- En mode Modifier, les quatre actions d'une radio (favori, modifier, supprimer, déplacer) passent sur une ligne sous le nom, qui retrouve toute la largeur.
- Le bouton d'aide « ? » passe tout à droite de l'en-tête, avec un espace entre lui et le bouton de réglages.
- Toucher dans la liste la radio en cours d'écoute la met en pause (au lieu de relancer la lecture).
- La mise en favori se fait par une étoile à cocher ou décocher sur chaque ligne en mode Modifier ; l'entrée « Ajouter aux favoris » du menu d'appui long est retirée.
- Les artefacts de la CI (APK de debug, rapports de tests, de qualité et Trivy) sont conservés 7 jours au lieu de 90 ; les fichiers des Releases ne sont pas concernés.
- L'écran du lecteur affiche des barres d'égaliseur animées dans l'étiquette d'état tant que la lecture est en cours ; elles s'immobilisent en pause, en connexion ou hors réseau.
- Les tags de la station reviennent sur l'écran du lecteur (retirés par erreur avec la ligne de tags de la barre de filtre, #140).
- Identité « Affiche » plus fine (#147) : filets de 1,5 px au lieu de 3 (2 px pour les séparateurs forts, 1 px pour les cases), titres en Bricolage Grotesque Bold au lieu d'ExtraBold (police variable, remplace les deux fichiers statiques). Couleurs, angles droits et pochettes inchangés.
- Android Auto (#144) : l'arbre de médias se réduit à deux listes, « Favoris » et « Toutes les radios » (le groupement par tag, qui donnait trop de dossiers d'une seule radio, est abandonné), chacune commençant par une entrée « Au hasard » qui tire une station dans cette liste ; un bouton « Au hasard » (station tirée parmi celles du filtre du téléphone) est ajouté à l'écran de lecture et à la notification.
- « Suivante » et « précédente » (écran, notification, Android Auto, volant) respectent le filtre de tags et de favoris : le filtre est mémorisé et la file de lecture le suit (la radio en cours y reste même si le filtre l'exclut).
- Le bouton + ouvre un sous-menu qui réunit les trois accès à l'ajout d'une radio : recherche dans l'annuaire, saisie à la main et importation d'un fichier .m3u (le bouton de recherche et l'import des paramètres disparaissent).
- L'export .m3u passe dans la barre d'action sous l'en-tête et exporte la liste affichée (filtre de tags et favoris pris en compte) ; la barre place les filtres (tags, favoris) à gauche, la radio au hasard au milieu et l'export à droite.
- Les tags n'apparaissent plus sur l'écran du lecteur ni sous forme de pastilles dans la barre : le bouton de sélection des tags affiche le nombre de tags choisis.
- Version 1.5.0 (`versionName`, `versionCode` 10500).

### Corrigé
- Une radio ajoutée depuis la recherche sans tags dans l'annuaire reçoit désormais ses tags tout de suite (requête dédiée à l'ajout) au lieu d'attendre le prochain lancement de l'appli.

### Supprimé
- Fiche « Infos sur l'artiste » (#141, #142, #143), jamais publiée : le plus souvent elle ne ramenait rien.

## [1.4.2] - 2026-12-20

### Corrigé
- Le titre et l'interprète du morceau ne s'affichaient pas dans l'APK de la Release (R8 renommait les méthodes de `Player.Listener` que le mandataire de `ZappingPlayer` identifie par leur nom) : règle de conservation ajoutée dans `proguard-rules.pro`.

## [1.4.1] - 2026-12-19

### Corrigé
- Test unitaire instable « serveur injoignable » (`StreamProbeTest`) : le port testé est maintenant vérifié fermé avant la sonde, au lieu de dépendre d'un port tout juste rendu.
- Le titre et l'interprète du morceau en cours ne s'affichaient jamais : ExoPlayer donne priorité au nom de la station sur le titre ICY. Le service lit désormais lui-même le titre ICY, le sépare en titre et artiste et le republie aux écrans, à la notification et à Android Auto à chaque nouveau morceau.

## [1.4.0] - 2026-12-19

### Modifié
- Android Auto : les radios s'affichent en liste (petite pochette + nom) au lieu de grosses tuiles, et la couleur d'accent de l'appli passe au jaune-vert « Affiche ».
- Lecture au branchement Bluetooth : on choisit désormais plusieurs appareils (voiture, enceinte…) au lieu d'un seul, et chacun peut avoir sa radio à lancer ; sans radio associée, la dernière écoutée repart (même si elle était en pause). L'ancien réglage à un appareil est repris automatiquement.
- Accessibilité (TalkBack) : titres et libellés de section annoncés comme titres, interrupteurs des réglages annoncés avec leur intitulé, statut de lecture et erreurs de test de flux annoncés automatiquement, boutons d'édition de la liste portés à 48 dp (#113).
- Préparation Google Play : `targetSdk` 36 avec affichage bord à bord (marges des barres système) (#109), AAB signé joint à la Release en plus de l'APK (#110), minification et réduction des ressources R8 en release (#111), politique de confidentialité (#112).
- README revu : la lecture au branchement Bluetooth est présentée comme indépendante d'Android Auto, la reprise automatique à la connexion Android Auto est décrite à part, et de nouvelles captures illustrent la recherche par nom et par style, les radios similaires, le raccourci d'accueil, la minuterie et le réglage Bluetooth multi-appareils (`ScreenshotsTest` complété).
- Version 1.4.0 (`versionName`, `versionCode` 10400).

### Corrigé
- Android Auto : le logo d'une station s'affichait parfois comme une tuile vide ; le service télécharge désormais le logo lui-même (redirections http vers https suivies, mis sur une plaque claire, gardé en cache) et le fournit à la voiture, avec la pochette générée en attendant ou si le logo est inutilisable (#107).

### Sécurité
- Release : aucun cache Gradle restauré dans le job qui signe (#118) et jeton GitHub retiré de `.git/config` pendant le build (#119).
- Logos Android Auto : mémoire bornée (cache LRU de 8 Mo, JPEG au lieu de PNG) et mises à jour de la liste regroupées (#120) ; échéance de 20 s par logo, 1 Mio et 50 Mpx au plus, 3 téléchargements en parallèle, pas de redirection https → http (#121).
- Politique de confidentialité complétée : radios similaires, comptage des écoutes, exploration et logos en arrière-plan (#122).

## [1.3.0] - 2026-12-17

### Ajouté
- Onglets « Nom » / « Style » en haut de « Rechercher une station » : on bascule librement entre la recherche par nom et l'exploration par style, chaque mode conservant sa requête, ses styles et ses filtres ; le bouton « Explorer par style » est remplacé par l'onglet (#105).
- « Radios similaires » : un appui long sur une station de la liste propose de la retrouver dans Radio Browser, de reprendre ses styles et de lister les stations qui en partagent le plus (classées par styles communs puis popularité), avec écoute d'essai et ajout (#100).
- Écran « Explorer par style » (accessible depuis « Rechercher une station ») : liste des styles de Radio Browser par popularité, choix d'un à trois styles, filtres facultatifs de pays et de langue, puis stations qui portent tous les styles choisis, avec écoute d'essai et ajout (#99).
- Écran « Licences open source » (Réglages > À propos) avec les textes Apache 2.0 et SIL OFL des composants tiers et le crédit Radio Browser, et fichier `NOTICE` à la racine du dépôt (#83).

### Sécurité
- Le wrapper Gradle vérifie la somme SHA-256 de la distribution téléchargée (`distributionSha256Sum`), y compris dans le job de release qui signe l'APK (#95).

### Modifié
- README : présentation de « Explorer par style » et de « Radios similaires » ; version 1.3.0 (`versionName`, `versionCode` 10300) (#103).
- Workflows GitHub Actions : toutes les actions sont épinglées par SHA complet (avec le numéro de version en commentaire) pour qu'un tag déplacé ne puisse pas exécuter de code malveillant pendant la release, et le job de release utilise l'environnement `release` (relecteur obligatoire) qui porte les secrets de signature (#87).

## [1.2.0] - 2026-12-16

### Ajouté
- Raccourci d'écran d'accueil pour n'importe quelle station : un appui long sur une ligne de la liste propose « Créer un raccourci d'accueil » (plus seulement pour la station épinglée) ; lancer le raccourci ouvre l'application et lance directement cette station, et supprimer la station désactive son raccourci avec un message clair (#74).

### Modifié
- L'écran « Annuaire » s'appelle désormais « Rechercher une station » (« Search for a station » en anglais), ainsi que le bouton de recherche de la liste (#75).
- README : l'écran de recherche est présenté sous son nom « Rechercher une station » (#79).
- Version 1.2.0 (`versionName`, `versionCode` 10200) (#81).

### Supprimé
- Fonction d'épingle de station : une station ne passe plus en tête de liste (l'ordre se règle par glisser-déposer) et le repère « épinglée » disparaît ; les données déjà enregistrées restent lisibles (l'ancien marqueur d'épingle est ignoré) et les raccourcis d'accueil déjà créés continuent de lancer leur station (#73).

## [1.1.0] - 2026-12-15

### Ajouté
- Favori en un geste : un appui long sur une station propose de l'épingler en tête de liste (une seule à la fois, repère « épinglée » sur sa ligne) ; l'ordre manuel des autres est conservé et la station retrouve sa place si on la désépingle ; la liste d'Android Auto et le zapping suivent le même ordre ; une station épinglée peut avoir un raccourci d'écran d'accueil qui lance directement sa lecture, même application fermée ; désépingler ou supprimer la station désactive le raccourci avec un message clair (#55).
- Qualité de flux au choix : une station peut avoir plusieurs URL, chacune avec un libellé (« Haute », « Basse »…) ; le formulaire d'ajout et de modification permet de les ajouter, modifier, supprimer et ordonner (le premier est le flux par défaut) et teste chaque flux ; le lecteur propose un sélecteur de qualité seulement si la station a plusieurs flux, le choix est mémorisé par station et appliqué sans couper la lecture ; si le flux choisi est abandonné, le lecteur propose de se replier sur un autre ; l'annuaire Radio Browser propose à l'ajout les variantes de même nom (débit et codec) ; le stockage local existant est lu sans perte (#54).
- Minuterie d'endormissement (15, 30 ou 60 min) dans le lecteur : compte à rebours visible, annulation à tout moment, fondu de 5 s puis arrêt de la lecture à l'échéance ; elle est gérée par le service (elle survit à la mise en arrière-plan) et une nouvelle durée remplace la précédente (#53).
- Artiste et titre séparés : le titre ICY « Artiste - Titre » est publié en deux champs dans les métadonnées de la session (notification, Android Auto) et affiché séparément dans le lecteur et le mini-lecteur, le nom de la station restant visible ; un titre vide, absurde (sans lettre ni chiffre) ou non analysable s'affiche en entier sans artiste (#52).
- Lecture au branchement Bluetooth du véhicule (AA-07) : option des réglages désactivée par défaut, choix de la voiture parmi les appareils appairés, permission `BLUETOOTH_CONNECT` demandée seulement à l'activation, reprise de la dernière station si elle jouait à la coupure, par liaison au service (compatible avec les restrictions Android 12+ sur les services de premier plan lancés en arrière-plan) (#36).

### Corrigé
- Zapping : « suivante » et « précédente » (lecteur plein écran, notification, Android Auto) passent par toutes les stations de la liste, y compris celles ajoutées, importées, épinglées ou réordonnées après le choix de la station en cours ; la file de lecture est resynchronisée avec la liste avant chaque saut, sans couper le flux en cours (#64).
- Workflow `release.yml` : `apksigner` est désormais pris dans la version la plus récente de build-tools (le joker précédent échouait quand le runner en contient plusieurs), le déclencheur « push de tag » est retiré pour qu'une Release publiée depuis l'interface ne lance qu'une seule exécution, et un lancement manuel (tag en paramètre) permet de compléter une Release existante (#50).

### Modifié
- Liste des stations : le grand titre « Stations » de l'en-tête est retiré (il n'apportait rien) ; le compteur et les boutons (modifier, recherche, ajouter, réglages) restent et la liste gagne la place libérée (#70).
- README : présentation des nouveautés depuis la 1.0.0 (favori épinglé, qualités multiples, artiste/titre, minuterie, lecteur sur un écran, Bluetooth) et retrait de la section sur l'intégration continue ; captures d'écran régénérées (#68).
- Formulaire multi-qualités plus lisible : chaque flux est un bloc au fond alterné (numéro, flux par défaut repéré par une bande et une étiquette, état « vérifié / à tester / injoignable » après le test, boutons monter / descendre / supprimer), le bouton « Ajouter une qualité » est retiré (les flux viennent de la recherche d'annuaire) et le test global des flux est conservé (#66).
- Lecteur plein écran : la pochette passe à gauche du nom de la station (4 lignes au plus), le bloc artiste/titre est plus compact et la minuterie tient sur une seule ligne (le compte à rebours et « Annuler » remplacent les trois durées), si bien que tout tient sur un écran sans défilement, y compris sur un petit écran ; le nom de la station en lecture défile en boucle dans la liste et le mini-lecteur quand il est trop long (#60).
- Le workflow `release.yml` fonctionne aussi quand la Release est publiée à la main depuis l'interface GitHub (qui crée le tag à la publication) : l'APK signé est ajouté à la Release existante, les notes du changelog ne sont posées que si son texte est vide, et une même version n'est pas publiée deux fois (#48).

## [1.0.0] - 2026-12-15

### Ajouté
- README.md en français (présentation, fonctionnalités, installation de l'APK et activation des sources inconnues d'Android Auto, compilation, publication, CI, organisation du dépôt, crédits) avec captures d'écran réelles `docs/screenshots/` générées sur la JVM par `ScreenshotsTest` (Robolectric + Roborazzi, désactivé par défaut) (#46).
- Licence MIT (fichier `LICENSE`) (#46).
- Workflow GitHub Actions `release.yml` : un tag `X.Y.Z` compile l'APK de release signé avec une clé stockée dans les secrets du dépôt et publie une Release GitHub (APK, `SHA256SUMS.txt`, notes tirées de ce changelog) (#46).
- Recherche de stations dans l'annuaire Radio Browser (bouton 🔍 de la liste) : saisie temporisée, serveurs découverts par DNS avec liste de secours et repli de l'un à l'autre, User-Agent `AutoWebradio/<version>` sans donnée personnelle, résultats avec pays, codec, débit et logo (pochette générée sinon), écoute d'essai en un toucher, comptage des clics auprès de l'annuaire, ajout via le formulaire pré-rempli dont le test de lecture est relancé, états vide / hors connexion / erreur avec « Réessayer » ; textes en français et en anglais (#44).
- Icône « Cadran » (échelle de fréquences et aiguille jaune-vert sur noir) : icône adaptative avec calque monochrome pour les icônes thématiques d'Android 13 et icône ronde, pictogramme monochrome de notification média, écran de démarrage Android 12+ sur fond noir, manifeste mis à jour, et assets de présentation dans `docs/store/` (icône 512×512, idée de visuel 1024×500) ; rien n'est publié (#42).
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
- Version 1.0.0 (`versionName`, `versionCode` 10000) ; le dépôt passe de « privé sans licence » à public sous licence MIT ; l'issue #36 (lecture au branchement Bluetooth, AA-07) est reportée en V2 (#46).
- Identité visuelle « Affiche » : thèmes clair et sombre à angles droits, filets épais et accent jaune-vert fluo, polices Bricolage Grotesque et JetBrains Mono, pochettes générées (initiale géante sur aplat de couleur stable) pour les stations sans logo, logos sur plaque claire, lecteur plein écran ouvert depuis le mini-lecteur (titre ICY en bloc inversé), formulaire d'ajout / modification plein écran, mode « Modifier » pour éditer, supprimer et réordonner, import / export et « À propos » déplacés dans les réglages ; la pochette générée est aussi le visuel des stations sans logo dans Android Auto et la notification (#40).
- Migration de la chaîne d'outils : AGP 9.5.3 (Kotlin intégré), Kotlin 2.5.0 avec le plugin Gradle Compose Compiler, Compose BOM 2026.12.00, Media3 1.11.1, Coil 3, compileSdk 37.1 ; remplace la PR Dependabot #29 (#30).
- Le projet Android est extrait du workflow CI vers un projet Gradle versionné (wrapper 8.7, `.gitignore`, CI simplifiée à `./gradlew assembleDebug`) (#1).
- Questions ouvertes de la V1 tranchées : nom « AutoWebradio » et paquet `fr.korbier.autowebradio`, minSdk 26, interface en français et anglais, logos saisis à la main en V1 (automatiques en V2), dépôt privé sans licence, V3 différée, pile Kotlin/Media3/Compose (#2).
- L'application est renommée « AutoWebradio » et son paquet devient `fr.korbier.autowebradio` (`namespace`, `applicationId`, sources Kotlin, nom de l'artefact CI) (#14).

### Supprimé
- Réglage « Lire au branchement Bluetooth du véhicule », qui n'avait aucun effet : son interrupteur, ses textes et le champ `bluetoothPlay` sont retirés ; une ancienne valeur enregistrée est simplement ignorée (#46).

[Non publié]: https://github.com/Korbier/auto-webradio/compare/1.5.1...HEAD
[1.5.1]: https://github.com/Korbier/auto-webradio/compare/1.5.0...1.5.1
[1.5.0]: https://github.com/Korbier/auto-webradio/compare/1.4.2...1.5.0
[1.4.2]: https://github.com/Korbier/auto-webradio/compare/1.4.1...1.4.2
[1.4.1]: https://github.com/Korbier/auto-webradio/compare/1.4.0...1.4.1
[1.4.0]: https://github.com/Korbier/auto-webradio/compare/1.3.0...1.4.0
[1.3.0]: https://github.com/Korbier/auto-webradio/compare/1.2.0...1.3.0
[1.2.0]: https://github.com/Korbier/auto-webradio/compare/1.1.0...1.2.0
[1.1.0]: https://github.com/Korbier/auto-webradio/compare/1.0.0...1.1.0
[1.0.0]: https://github.com/Korbier/auto-webradio/releases/tag/1.0.0
