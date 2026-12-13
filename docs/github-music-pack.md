# APK GitHub slim et pack musique téléchargeable

> **Statut : proposition de conception — backlog, non implémentée.**
> Rédigé le 2026-12-12, après la release 0.35.2 (Play Asset Delivery pour
> Play, APK GitHub complet à ~131 Mo).
> Objectif : réduire fortement la taille des mises à jour GitHub en sortant
> les 102 pistes d'ambiance de l'APK, sans casser l'installation ni les
> données utilisateur.

## 1. Contexte

- **Play** : la bande son est déjà livrée par le module Play Asset Delivery
  `soundtrack_pack` (`fast-follow`). Ce document ne concerne **pas** Play.
- **GitHub** : l'APK release embarque encore les 102 `.ogg` via le source set
  `github`. Il pèse ~131 Mo, dont ~96,7 Mo de musique.
- Chaque mise à jour GitHub fait donc retélécharger la musique, même quand
  elle n'a pas changé.
- L'updater intégré télécharge l'APK de la release GitHub, vérifie son
  SHA-256 publié dans le corps de la release, puis l'installe avec la même
  clé de signature.

## 2. Gain attendu

| Élément | Taille |
|---|---|
| APK GitHub actuel (avec musique) | ~131 Mo |
| Musique embarquée (102 OGG) | ~96,7 Mo |
| APK « slim » sans musique | ~35 Mo |
| Pack musique `.zip` | ~97 Mo |

- **Mises à jour** : ~35 Mo au lieu de ~131 Mo.
- **Première installation** : 35 Mo + pack optionnel de 97 Mo. L'utilisateur
  peut choisir de ne pas télécharger la musique.
- **APK complet** : conservé comme installation « tout-en-un » hors ligne.
- La musique change rarement : le pack ne sera téléchargé qu'une fois par
  version de musique.
- Les OGG sont déjà très compressés (~42 kbps par piste) ; réencoder ne
  gagnerait presque rien. Le découpage APK/pack est la bonne réponse.

## 3. Décisions de conception

| Sujet | Décision proposée |
|---|---|
| APK GitHub par défaut | **slim**, sans musique |
| APK complet | variante séparée, même `versionCode` et même signature, publiée dans une release « offline » |
| Pack musique | zip dans une **release permanente dédiée**, jamais supprimée par le ménage |
| Manifeste | petit `music-pack.json` attaché à la release d'application |
| Vérification | comparaison `version` + `sha256` ; aucun téléchargement si identique |
| Téléchargement | cache interne, vérification SHA-256, installation atomique |
| Lecture | fichiers extraits dans `filesDir/music/` (MVP) ; lecture directe du zip en option |
| Play | PAD `fast-follow`, hors périmètre de ce document |
| Updater | sélection explicite de l'APK slim par nom, compatibilité avec les anciennes versions |

## 4. Schéma des releases

```text
Release latest (application)
  La-Marche-des-Ames-vX.Y.Z.apk        ← slim, ~35 Mo, utilisé par l'updater
  music-pack.json                       ← manifeste du pack courant
  Notes :
    SHA-256 APK : <sha256 du slim>
    Music-Pack : vN <sha256>

Release offline-vX.Y.Z (non latest)
  La-Marche-des-Ames-vX.Y.Z-full.apk   ← ~131 Mo, installation tout-en-un

Release music-pack-vN (permanente, jamais supprimée)
  soundtrack.zip                        ← ~97 Mo
```

### Pourquoi séparer le full APK

L'updater actuel (≤ 0.35.2) prend le **premier asset `.apk`** de la release
latest. Si la release contient à la fois le slim et le full, une ancienne
version risque de télécharger le mauvais fichier. La première release slim ne
doit donc contenir **qu'un seul `.apk`** dans latest ; le full va dans une
release « offline » séparée, liée depuis les notes. Une fois que tout le monde
a un updater récent (sélection par nom), les deux pourront coexister.

### Pourquoi une release pack permanente

La règle actuelle ne garde que la dernière et la précédente release GitHub.
Si le pack est attaché à une release d'app qui sera supprimée, les
installations pointeront vers une URL morte. Le pack doit vivre dans une
release dédiée (`music-pack-vN`), exclue du nettoyage, avec une URL stable :

```text
https://github.com/brunothesatellite/idle-step-rpg/releases/download/music-pack-vN/soundtrack.zip
```

## 5. Manifeste du pack

Fichier `music-pack.json`, attaché à la release latest :

```json
{
  "version": 3,
  "sha256": "…",
  "size": 101386970,
  "files": 102,
  "url": "https://github.com/brunothesatellite/idle-step-rpg/releases/download/music-pack-v3/soundtrack.zip"
}
```

- `version` : entier incrémenté à chaque changement de musique.
- `sha256` : empreinte du zip complet.
- `size` : taille attendue, pour l'affichage et la vérification d'espace.
- `files` : nombre de pistes attendues.
- `url` : URL stable du pack.

L'app lit le manifeste via l'API GitHub (déjà utilisée par l'updater),
compare `version`/`sha256` avec l'état installé, et ne télécharge que si
nécessaire. Le manifeste peut aussi être publié dans une release dédiée si
l'on veut pouvoir changer le pack sans release d'app ; pour le MVP, le lier à
la release d'application est plus simple et versionné.

## 6. État côté application

État persistant proposé (préférences dédiées) :

- `music_pack_version` (entier) ;
- `music_pack_sha256` (hex) ;
- `music_pack_dir` (dossier d'installation) ;
- `music_pack_installed_at` ;
- `music_pack_last_check` (horodatage).

Résolution de la source musicale, par priorité :

1. **assets** : Play PAD (`fast-follow`) ou APK GitHub complet ;
2. **fichiers internes** : pack téléchargé dans `filesDir/music/` ;
3. **aucune** : musique silencieuse, l'app reste jouable.

Le chemin logique des pistes reste `music/<biome>_<variante>.ogg` : la logique
de jeu et les clés de biome ne changent pas. Seule la résolution de l'URI
change (`asset:///…` ou `file:///…`).

## 7. Flux utilisateur

### Première installation (APK slim)

1. L'app démarre sans musique.
2. Réglages / premier lancement : « Musiques d'ambiance — ~97 Mo —
   Télécharger / Plus tard ».
3. Téléchargement avec progression, Wi-Fi recommandé, possibilité de
   reprendre ou annuler.
4. Vérification SHA-256, installation atomique, musique disponible.

### Mise à jour de l'application

1. L'updater télécharge le slim (~35 Mo), vérifie le SHA, installe.
2. Au lancement, l'app compare le manifeste du pack avec l'état installé.
3. Pack inchangé → aucun téléchargement.
4. Pack changé → proposition de téléchargement (ou téléchargement silencieux
   sur Wi-Fi selon réglage).

### Vérification manuelle

- Réglages → « Vérifier les mises à jour » : vérifie l'APK et le pack.
- Au plus une vérification automatique par mise à jour d'app (ou par jour),
  pas à chaque lancement.

### Changement de canal

- **GitHub slim → Play** : Play installe son pack PAD. L'app doit supprimer
  le pack GitHub téléchargé pour éviter 97 Mo en double.
- **Play → GitHub slim** : le pack PAD disparaît avec les splits Play ;
  l'app utilise le pack téléchargé s'il existe, sinon propose le
  téléchargement.
- Même package, même clé, même `versionCode` : les données sont conservées ;
  seule la source de musique change.

## 8. Pipeline de téléchargement et d'installation

1. Lire le manifeste ; comparer version/hash.
2. Vérifier l'espace libre (voir section 9).
3. Télécharger le zip dans `cacheDir` avec progression.
4. Vérifier la taille et le SHA-256.
5. Valider le contenu du zip (section 11).
6. Extraire dans un dossier temporaire de `filesDir`.
7. Installer atomiquement : renommer le dossier temporaire vers
   `filesDir/music/` (ou `music-vN/` + pointeur).
8. Mettre à jour les préférences.
9. Supprimer le zip et l'ancien pack.

En cas d'échec à n'importe quelle étape : conserver l'ancien pack, supprimer
les fichiers temporaires, proposer de réessayer. Ne jamais laisser un pack
partiel utilisable.

### Reprise et arrière-plan

- GitHub supporte les requêtes HTTP Range sur ses assets (à vérifier lors de
  l'implémentation) : reprise possible avec `Range`.
- Téléchargement initié par l'utilisateur avec progression dans l'app.
- `WorkManager` pour les reprises/retries ; notification optionnelle pour un
  téléchargement long. Ne pas lancer 97 Mo silencieusement en arrière-plan.

## 9. Stockage

- Pack installé : ~97 Mo dans `filesDir`.
- Avec extraction : ~194 Mo de pointe pendant l'installation (zip + extrait),
  puis ~97 Mo.
- Vérifier l'espace libre avant de commencer (marge de sécurité).
- `allowBackup="false"` : le pack n'est pas sauvegardé dans le cloud ; une
  réinstallation le retélécharge.
- Sur Play, supprimer le pack GitHub téléchargé pour éviter le doublon avec
  le pack PAD.

## 10. Extraction ou lecture directe du zip

- **MVP recommandé** : extraire les 102 OGG dans `filesDir/music/` puis
  supprimer le zip. Simple, robuste, compatible avec le code audio actuel.
- **Optimisation** : conserver le zip et lire les OGG directement. Media3
  1.4.1 ne fournit pas de `ZipFileDataSource` ; il faudrait un `DataSource`
  custom basé sur `ZipFile` + offset/length (entrées non compressées) ou une
  extraction à la demande dans le cache.
- Décision : commencer par l'extraction complète ; envisager la lecture
  directe seulement si l'espace disque devient un problème.

## 11. Sécurité et intégrité

- HTTPS uniquement ; URL restreinte au dépôt officiel.
- SHA-256 du zip vérifié avant toute extraction.
- Validation du zip :
  - entrées uniquement sous `music/` ;
  - extension `.ogg` uniquement ;
  - pas de `../`, pas de chemin absolu, pas de symlink ;
  - nombre de fichiers et taille totale bornés ;
  - rejet de tout contenu inattendu.
- Installation atomique ; jamais de pack partiel utilisé.
- Aucun code exécuté depuis le pack : uniquement des données audio.

## 12. Build

- Variante GitHub **slim par défaut** : le source set `github` n'inclut plus
  `soundtrack_pack/src/main/assets`.
- Variante GitHub **full** : activée par une propriété Gradle
  (ex. `-PwithMusic=true`) ou une dimension de flavor. Même `versionCode`,
  même signature, même `applicationId` que le slim.
- Play : PAD `fast-follow`, hors périmètre de ce document.
- Les deux APK GitHub doivent pouvoir être installés l'un sur l'autre sans
  perte de données (même version, même clé).
- Le build de release doit produire et vérifier les deux APK.

## 13. Updater

- Sélectionner explicitement l'asset slim par nom (ex.
  `La-Marche-des-Ames-vX.Y.Z.apk`), pas « le premier `.apk` ».
- Garder le contrat `SHA-256 APK : …` dans le corps pour les anciennes
  versions.
- Ajouter éventuellement `Music-Pack : vN <sha256>` pour les humains.
- Transition : la première release slim ne contient qu'un `.apk` dans latest ;
  le full est dans une release offline séparée.
- Les releases `music-pack-*` ne doivent **jamais** être supprimées par le
  nettoyage des releases.

## 14. UI / UX

- Section « Musiques » dans les réglages :
  - état : intégrées / téléchargées / absentes ;
  - version et taille ;
  - boutons Télécharger / Mettre à jour / Supprimer ;
  - préférence Wi-Fi uniquement ;
  - espace libre requis.
- Bandeau discret au premier lancement si les musiques sont absentes.
- Avertissement data mobile avant un téléchargement de ~97 Mo.
- Possibilité de jouer sans musique.

## 15. Processus de release

1. Construire le slim, le full (optionnel) et le pack si la musique a changé.
2. Uploader le pack dans une release permanente `music-pack-vN` **une seule
   fois** par version de musique.
3. Uploader `music-pack.json` dans la release latest.
4. Notes : `SHA-256 APK : <slim>` (contrat updater), `SHA-256 APK complet :
   <full>`, `Music-Pack : vN <sha256>`.
5. Exclure les releases `music-pack-*` du ménage « deux dernières releases ».
6. Mettre à jour `stats.html` et la documentation.

## 16. Risques et limites

- **GitHub n'est pas un CDN** : 97 Mo par pack, débit variable, pas de SLA.
  Pour un large public, un CDN (Cloudflare R2, Backblaze B2) serait plus
  rapide ; GitHub reste possible pour commencer.
- **Nettoyage** : une release pack supprimée casse les installations.
- **Transition** : les utilisateurs actuels ont la musique dans l'APK ; passer
  au slim supprime la musique embarquée et impose un téléchargement (ou
  l'installation du full APK). À expliquer dans les notes.
- **Espace** : 97 Mo de pack + éventuellement 97 Mo temporaires.
- **Double stockage** lors d'un passage GitHub → Play : prévoir le nettoyage.
- **Complexité** : manifeste, téléchargement, reprise, vérification, UI,
  tests, release multi-artefacts.
- **Compatibilité** : l'updater des anciennes versions ne doit pas choisir le
  full APK par erreur.

## 17. Alternatives

- **Garder l'APK complet et réduire la musique** : gain faible, OGG déjà très
  compressés.
- **Streaming** : mauvaise idée pour 102 pistes et l'usage hors ligne.
- **CDN dédié** : meilleur débit, dépendance externe.
- **APK splits** : adapté à Play, pas au sideload GitHub.
- **Pack par fichiers individuels** : ne télécharge que les pistes modifiées,
  mais 102 requêtes et gestion de versions plus complexe ; à envisager
  seulement si la musique change souvent.

## 18. Plan par phases

### Phase 1 — MVP

- APK GitHub slim par défaut + full APK séparé ;
- pack zip dans une release permanente + `music-pack.json` ;
- téléchargement manuel/premier lancement, vérification SHA, extraction ;
- section Réglages, Wi-Fi, espace libre ;
- updater qui sélectionne le slim ;
- tests de non-régression et de mise à jour.

### Phase 2 — Confort

- vérification automatique après mise à jour d'app ;
- reprise/retry, notification de progression ;
- lecture directe du zip si souhaité ;
- nettoyage du pack GitHub lors du passage à Play.

### Phase 3 — Optimisation

- téléchargement par fichiers/delta si la musique change souvent ;
- CDN si GitHub limite le débit.

## 19. Plan de tests

- Parsing du manifeste, comparaison version/hash.
- Téléchargement complet, interruption, reprise, annulation.
- SHA invalide, zip corrompu, zip avec entrée inattendue, path traversal.
- Espace insuffisant, réseau absent, data mobile.
- Installation atomique : ancien pack conservé en cas d'échec.
- Premier lancement sans musique, puis avec pack.
- Mise à jour d'app avec pack inchangé (aucun téléchargement).
- Mise à jour de pack (téléchargement).
- Passage slim ↔ full, GitHub ↔ Play, données conservées.
- Suppression du pack et retéléchargement.
- Vérification du contrat updater et des SHA publiés.

## 20. Questions ouvertes

- Le pack doit-il être lié à la release d'app ou à une release dédiée
  permanente ? (Recommandation : release dédiée permanente.)
- Extraction complète ou lecture directe du zip ? (Recommandation : extraction
  pour le MVP.)
- Téléchargement automatique après mise à jour ou uniquement sur action
  utilisateur ? (Recommandation : proposition, Wi-Fi, jamais silencieux en
  data mobile.)
- Faut-il un CDN dès le départ ? (Recommandation : non, GitHub d'abord.)
- Le full APK reste-t-il publié à chaque release ou seulement sur demande ?
  (Recommandation : release offline séparée, non latest.)

## 21. Backlog

Cette proposition est **documentée mais non implémentée**. Elle est reprise
dans [`reste-a-faire.md`](reste-a-faire.md), section 6 « Technique », sous
« APK GitHub slim + pack musique ». Aucun code, build ou release n'est modifié
par ce document.
