# Spécifications fonctionnelles (v0.1)

> Source : page Notion « 02 · Spécifications fonctionnelles (v0.1) » (https://app.notion.com/p/43615289b4a881e5a8dddb22a2c17acc), importée telle quelle.

Version 0.1 du 14 décembre 2026. Document de travail, à reprendre sur PC.

## 1. Contexte et objectifs

**Objectif produit.** Un lecteur de webradios minimaliste, fiable en voiture, qui ne propose que les stations choisies par l'utilisateur, utilisable aussi seul sur le téléphone, sans Android Auto.

**Principes directeurs**

- **Zéro bruit** : pas de catalogue mondial, pas d'onglets « Tendances » ou « Podcasts », pas de pub.
- **Zéro serveur** : tout est stocké localement, aucune base de données à maintenir.
- **Zéro compte** : aucune inscription, aucune collecte de données.
- **Sécurité au volant d'abord** : rien qui demande une saisie ou une attention sur l'écran de la voiture.

**Hors périmètre** : podcasts, enregistrement, programmation horaire, réseau social, synchronisation cloud, lecture de musique locale.

## 2. Périmètre par versions

| Version | Contenu | Statut |
| --- | --- | --- |
| V1 — Usage personnel complet | Gestion des stations par URL, lecteur autonome sur téléphone, Android Auto, résilience réseau, réglages | Prioritaire |
| V2 — Recherche d'annuaire | Ajout d'une station par recherche dans Radio Browser | Ensuite |
| V3 — Publication Play Store | Version gratuite limitée + achat unique, politique de confidentialité, test fermé | Optionnel, décision différée |
| Plus tard | Détection de flux depuis une page web (WebView) | À réévaluer, fragile |

## 3. Scénarios d'usage principaux

1. **Monter en voiture** : le téléphone se connecte à Android Auto, la dernière station reprend toute seule si elle jouait à la coupure précédente.
2. **Zapper au volant** : les boutons Suivant / Précédent passent d'une station à l'autre, en boucle.
3. **Traverser un tunnel** : le son se coupe peut-être, mais l'appli se reconnecte seule, sans message bloquant.
4. **Écouter à la maison** : ouvrir l'appli sur le téléphone, toucher une station, écouter, verrouiller l'écran sans interrompre le son.
5. **Ajouter une station** : coller une URL, vérifier que ça joue, enregistrer.

## 4. Exigences fonctionnelles

Priorités : **M** = indispensable pour la version concernée, **S** = souhaitable.

### 4.1 Gestion des stations

| Réf. | Exigence | Version | Prio. |
| --- | --- | --- | --- |
| ST-01 | Une station = nom, URL du flux, logo (optionnel), position dans la liste | V1 | M |
| ST-02 | Ajout par saisie ou collage d'une URL de flux | V1 | M |
| ST-03 | Formats pris en charge : MP3, AAC, OGG, HLS (.m3u8) | V1 | M |
| ST-04 | Fichiers de playlist .m3u et .pls : l'appli en extrait l'URL du flux à l'ajout | V1 | M |
| ST-05 | Test de lecture à l'ajout : la station n'est enregistrée qu'après vérification que le flux répond, avec message clair sinon | V1 | M |
| ST-06 | Nom pré-rempli automatiquement quand le flux le fournit (en-tête ICY), modifiable | V1 | S |
| ST-07 | Modifier, supprimer, réorganiser les stations (glisser-déposer) | V1 | M |
| ST-08 | ~~Station de référence pré-enregistrée au premier lancement~~ retirée (#114) : la liste est vide au premier lancement, avec un accès à la recherche d'annuaire | V1 | M |
| ST-09 | Import / export de la liste (fichier .m3u ou JSON) | V1 | S |
| ST-10 | Ajout par recherche dans l'annuaire Radio Browser : nom, logo et URL récupérés automatiquement | V2 | M |
| ST-11 | Dossiers / groupes de stations (ex. « Musique », « Infos »), visibles dans Android Auto | V3 | S |

### 4.2 Lecture

| Réf. | Exigence | Version | Prio. |
| --- | --- | --- | --- |
| LE-01 | Lecture en direct d'une station, démarrage rapide, arrêt propre au changement de station | V1 | M |
| LE-02 | Lecture en arrière-plan, écran verrouillé, avec notification média (lecture / pause, station suivante / précédente) | V1 | M |
| LE-03 | Affichage du titre en cours (métadonnées ICY) quand le flux les fournit, sur le téléphone et sur Android Auto | V1 | S |
| LE-04 | Mémorisation de la dernière station et de son état (en lecture / en pause) | V1 | M |
| LE-05 | Contrôle du volume par les commandes système, aucun réglage propre à l'appli | V1 | M |

### 4.3 Interface téléphone

| Réf. | Exigence | Version | Prio. |
| --- | --- | --- | --- |
| UI-01 | Écran principal : liste (ou grille) des stations avec logo et nom, la station en cours est identifiable d'un coup d'œil | V1 | M |
| UI-02 | Mini-lecteur persistant en bas : station, titre en cours, lecture / pause | V1 | M |
| UI-03 | Bouton « + » pour ajouter une station | V1 | M |
| UI-04 | Écran de réglages et écran « À propos » | V1 | M |
| UI-05 | Thème clair / sombre suivant le système | V1 | S |
| UI-06 | Interface en français, avec prévision d'une traduction anglaise | V1 | S |
| UI-07 | Éléments tactiles larges et contrastés, utilisables d'une main | V1 | M |

### 4.4 Android Auto

| Réf. | Exigence | Version | Prio. |
| --- | --- | --- | --- |
| AA-01 | Grille de grosses tuiles (logo + nom) reprenant les stations dans l'ordre choisi | V1 | M |
| AA-02 | Un seul toucher pour lancer une station, aucune saisie de texte | V1 | M |
| AA-03 | Boutons physiques du volant : Suivant / Précédent naviguent en boucle d'une station à l'autre | V1 | M |
| AA-04 | Reprise automatique au démarrage : si la radio jouait à la coupure du contact, elle reprend ; si elle était en pause, elle reste en pause | V1 | M |
| AA-05 | Commande vocale Google Assistant : « Mets [nom de la station] » | V1 | S |
| AA-06 | Aucun pop-up, aucune incitation à l'achat, aucune fenêtre bloquante sur l'écran de la voiture | V1 | M |
| AA-07 | Option : relancer la lecture à la connexion Bluetooth du véhicule, même sans Android Auto | V1 | S |

### 4.5 Résilience réseau

| Réf. | Exigence | Version | Prio. |
| --- | --- | --- | --- |
| RE-01 | Coupure de 0 à 10 s : reconnexions silencieuses toutes les 2 s, sans changer l'interface | V1 | M |
| RE-02 | Au-delà de 10 s : statut neutre « Reconnexion en cours… », tentatives espacées de 5 à 10 s pour ménager la batterie | V1 | M |
| RE-03 | Relance immédiate du flux dès que le système signale le retour d'une connexion valide | V1 | M |
| RE-04 | Mémoire tampon dimensionnée pour la mobilité : valeur cible de départ 10 à 20 s, à ajuster par essais sur route (le 3 à 5 s envisagé initialement est trop court pour absorber un tunnel) | V1 | M |
| RE-05 | Pas de message d'erreur bloquant en cas de coupure réseau | V1 | M |
| RE-06 | Flux définitivement injoignable : message explicite sur le téléphone, passage possible à la station suivante, jamais de blocage sur l'écran de la voiture | V1 | M |

### 4.6 Interruptions sonores

| Réf. | Exigence | Version | Prio. |
| --- | --- | --- | --- |
| IN-01 | Guidage GPS (Waze, Google Maps) : baisse temporaire du volume (environ 20 %) sans couper le flux | V1 | M |
| IN-02 | Appel téléphonique : mise en pause réelle (économie de données), puis reconnexion fraîche au direct à la fin de l'appel (pas de différé) | V1 | M |
| IN-03 | Débranchement du casque ou perte de la sortie audio : mise en pause | V1 | M |

### 4.7 Réglages

- Reprise automatique au démarrage d'Android Auto (activée par défaut).
- Lecture au branchement Bluetooth du véhicule (désactivée par défaut).
- Thème (système / clair / sombre).
- Réglage avancé du tampon réseau (masqué par défaut), à n'ajouter que si les essais en montrent le besoin.

### 4.8 Données et vie privée

- Tout est stocké localement sur l'appareil : liste de stations, dernière station, réglages.
- Aucun compte, aucun traceur, aucune statistique d'usage collectée par l'appli.
- Permissions minimales : Internet, service de premier plan (lecture audio), notifications, Bluetooth uniquement si l'option AA-07 est activée.
- Les seules requêtes réseau sont : le flux audio, les logos, et (V2) l'annuaire Radio Browser.

## 5. Exigences non fonctionnelles

- **Fiabilité** : la lecture ne doit pas s'interrompre quand l'écran se verrouille ni quand l'appli passe en arrière-plan.
- **Rapidité** : lecture audible en quelques secondes après le choix d'une station, sur réseau mobile correct.
- **Batterie et données** : consommation raisonnable, pas de boucle de reconnexion agressive.
- **Lisibilité** : contrastes élevés, tailles de police et zones tactiles généreuses.
- **Compatibilité** : version minimale d'Android à fixer, compatibilité avec Android Auto sur écran de voiture et en mode téléphone.
- **Maintenance** : une seule mise à jour technique par an prévue, notamment le niveau d'API cible exigé chaque année par Google si l'appli est publiée.

## 6. Critères d'acceptation de la V1

- Une station ajoutée par URL (flux direct ou playlist) est testée, enregistrée et jouable.
- L'appli joue en arrière-plan, écran verrouillé, avec contrôles dans la notification.
- Sur Android Auto : grille de stations, lancement en un toucher, zapping au volant, reprise au démarrage conforme à l'état à la coupure.
- Un tunnel ou une zone sans réseau de plus de 30 s se termine par une reprise automatique, sans intervention.
- Un guidage GPS baisse le volume sans couper la radio ; un appel met en pause puis relance le direct.
- L'appli fonctionne sans aucun compte et sans autre connexion que celles listées en 4.8.

Les parties V2 (annuaire), V3 (publication) et « plus tard » (détection depuis une page web) sont détaillées dans les pages 04, 05, 06 et 07 de l'espace Notion.
