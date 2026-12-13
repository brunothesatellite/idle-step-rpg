# Musique Play en fast-follow (Play uniquement)

> **Statut : implémentée sur la branche `music-fast-follow` (validation locale OK).**
> Périmètre : **uniquement la variante `play`**. La variante `github`
> (APK release/debug) doit rester strictement inchangée : musique embarquée,
> `asset:///music/...`, updater et signature.
> Document de référence : `docs/pad-google-play.md` (install-time, historique).

## 1. Objectif

Sortir la bande son du téléchargement bloquant de l'application Play et la
passer en **fast-follow** :

- l'installation/mise à jour Play ne télécharge plus les ~97 Mo de musique ;
- Play télécharge le pack automatiquement après l'installation, en
  arrière-plan ;
- le pack ne compte plus dans la taille affichée sur le Store ;
- les mises à jour suivantes ne téléchargent que l'APK métier (le pack est
  géré par Play) ;
- le jeu reste jouable sans musique tant que le pack n'est pas prêt.

## 2. Pourquoi fast-follow et pas install-time

Avec `install-time`, le pack est traité comme une partie de l'application :
Play peut le retélécharger en entier à chaque version, et il compte dans la
taille du Store. Avec `fast-follow`, Play le télécharge après l'installation,
le met à jour séparément et ne l'inclut pas dans la fiche Store.

Contreparties acceptées :

- la musique n'est pas garantie au tout premier lancement ;
- le téléchargement est piloté par Play (pas de contrôle fin de l'app sur le
  Wi-Fi ou le moment) ;
- l'app doit gérer les états « en cours / en attente Wi-Fi / prêt / erreur »
  et l'invalidation du pack après une mise à jour.

## 3. Architecture

### 3.1 Pack

`android/soundtrack_pack/build.gradle.kts` :

```kotlin
assetPack {
    packName.set("soundtrack_pack")
    dynamicDelivery {
        deliveryType.set("fast-follow")
    }
}
```

Le pack reste le même : 102 `.ogg` sous `music/`.

### 3.2 Dépendance Play Core

Dans `android/app/build.gradle.kts` :

```kotlin
dependencies {
    "playImplementation"("com.google.android.play:asset-delivery:2.3.0")
}
```

La dépendance est **uniquement** dans le flavor `play`. Le flavor `github` ne
la voit pas et l'APK GitHub ne doit contenir aucune classe
`com.google.android.play.core.assetpacks`.

### 3.3 Abstraction `MusicSource`

`src/main` définit l'interface et l'état :

- `MusicSource` : `status: StateFlow<MusicSourceStatus>`,
  `trackUri(relativePath): Uri?`, `refresh()`, `close()` ;
- `MusicSourceStatus` : état (`READY`, `DOWNLOADING`, `WAITING_FOR_WIFI`,
  `NOT_READY`, `ERROR`), progression, code d'erreur.

Deux implémentations, une par flavor :

| Flavor | Implémentation | URI |
|---|---|---|
| `github` | `EmbeddedAssetMusicSource` | `asset:///music/...` (toujours prêt) |
| `play` | `PlayAssetPackMusicSource` | `file://<assetsPath>/music/...` quand le pack est prêt |

La fabrique `MusicSourceFactory` a le même FQN dans `src/github` et `src/play` ;
`src/main` l'appelle sans dépendre de Play Core.

### 3.4 Résolution Play

`PlayAssetPackMusicSource` :

1. au démarrage, vérifie `AssetPackManager.getPackLocation("soundtrack_pack")` ;
2. si le pack est déjà téléchargé, utilise `assetsPath` ;
3. sinon, appelle `fetch(listOf("soundtrack_pack"))` et écoute
   `AssetPackStateUpdateListener` ;
4. expose la progression et l'état dans `status` ;
5. en cas de fallback `install-time` (rollback), utilise `asset:///` si
   `assets.list("music")` répond.

L'app ne bloque jamais sur le téléchargement.

### 3.5 `AmbientMusic`

- reçoit un `MusicSource` ;
- si le pack n'est pas prêt : pas de lecture, pas de crash ;
- observe `status` : démarre la musique dès que le pack devient prêt ;
- si le pack devient indisponible (mise à jour), met la musique en pause et
  attend qu'il redevienne prêt ;
- le reste (biome, variantes, fondu, volume) est inchangé.

### 3.6 UI

Dans **Réglages → Musique**, une ligne d'état discrète :

- « Téléchargement en attente… » ;
- « Téléchargement X % » ;
- « En attente du Wi-Fi » ;
- « Musiques indisponibles pour l'instant » + **Réessayer** ;
- rien quand tout est prêt.

Le jeu, l'onboarding et les autres écrans ne sont pas bloqués.

## 4. GitHub : non-régression garantie

La variante `github` ne doit pas changer :

- musique toujours embarquée via `sourceSets.github` ;
- `AmbientMusic` utilise `EmbeddedAssetMusicSource` et `asset:///` ;
- APK release/debug : 102 pistes, signature inchangée ;
- aucun code ni dépendance Play Core dans l'APK GitHub.

### Tests de non-régression

1. **CI `android.yml`** après `assembleGithubDebug` :
   - `assets/music/` = **102** entrées ;
   - les DEX de l'APK ne contiennent pas
     `com/google/android/play/core/assetpacks`.
2. **Build local** : `assembleGithubRelease` → `apksigner` (clé release) et
   102 pistes.
3. **Tests unitaires** : la variante `githubDebug` compile avec la fabrique
   `src/github` (pas de Play Core).
4. **Téléphone GitHub** : mise à jour en place, données conservées, musique
   audible (déjà validé sur 0.35.2 ; à refaire après merge).

## 5. Migration et release

- Prochaine release Play : **0.36.0 / versionCode 97** (96 est en production).
- Transition depuis 0.35.2 `install-time` :
  - l'ancien split install-time disparaît avec la mise à jour ;
  - le pack fast-follow est retéléchargé **une fois** ;
  - le jeu reste jouable sans musique pendant le téléchargement ;
  - les données de jeu sont conservées.
- Ordre : AAB Play en test interne → vérification sur le téléphone opt-in →
  promotion production progressive.
- Le canal GitHub reste indépendant (APK complet, release séparée).

## 6. Risques et points d'attention

- **Données mobiles** : fast-follow peut télécharger ~97 Mo sans action de
  l'utilisateur ; Play gère la politique Wi-Fi. Si c'est inacceptable,
  `on-demand` est l'alternative.
- **Premier lancement silencieux** : à expliquer dans l'UI et les notes.
- **Invalidation après mise à jour** : l'app doit re-vérifier le pack et
  afficher l'état.
- **Pas de garantie de delta** : Play gère les patches, mais la taille réelle
  doit être vérifiée sur plusieurs versions.
- **Play Core absent** (app non installée par Play) : l'app doit rester
  jouable sans musique ; le fallback assets/erreur est prévu.
- **Rollback** : repasser `deliveryType` à `install-time` ; le code Play garde
  le fallback `asset:///`.

## 7. Plan de tests

### Play (AVD, local testing)
- `bundlePlayDebug` + `bundletool --local-testing` ;
- fast-follow se comporte comme on-demand en local : vérifier l'appel
  `fetch`, la progression, puis la lecture audio ;
- ouvrir l'app avant la fin du téléchargement : pas de crash, musique absente,
  état visible.

### Play (téléphone, test interne)
- mise à jour 0.35.2 → 0.36.0 ;
- observer le téléchargement fast-follow ;
- ouvrir avant/après : jeu jouable, musique au bon moment ;
- vérifier les données et la taille Store.

### GitHub (non-régression)
- `assembleGithubDebug` : 102 pistes, pas de Play Core ;
- `assembleGithubRelease` : signature `0F:1A…`, 102 pistes ;
- installation sur le téléphone de test, données et musique.

## 8. Fichiers prévus

- `android/soundtrack_pack/build.gradle.kts` : `fast-follow` ;
- `android/app/build.gradle.kts` : `playImplementation` ;
- `android/app/src/main/java/.../audio/MusicSource.kt` ;
- `android/app/src/github/java/.../audio/MusicSourceFactory.kt` ;
- `android/app/src/play/java/.../audio/MusicSourceFactory.kt` ;
- `AmbientMusic.kt`, `App.kt`, `GameViewModel.kt`, `ui/Settings.kt` ;
- `res/values/strings.xml`, `res/values-fr/strings.xml` ;
- `.github/workflows/android.yml` : garde-fou GitHub ;
- `docs/pad-google-play.md`, `docs/github-music-pack.md`,
  `playstore/05-distribution/README.md`, `.opencode/agents/release.md`.

## 9. Validation effectuée

Le 2026-12-13, branche `music-fast-follow`, JDK 21 :

- `:app:testGithubDebugUnitTest` : **326 tests**, 0 échec ;
- `:app:lintGithubDebug` : OK ;
- `:app:assembleGithubDebug` : `assets/music/` = **102** entrées, aucune
  occurrence de `com/google/android/play/core/assetpacks` dans les DEX ;
- `:app:bundlePlayDebug` : `soundtrack_pack/assets/music/` = **102**,
  `base/assets/music/` = **0**, manifeste du pack `fast-follow`,
  `REQUEST_INSTALL_PACKAGES` absent du manifeste de base ;
- dépendance Play Core présente uniquement dans les DEX de l'AAB Play ;
- AVD `MarcheTest` (Android 15), installation via
  `bundletool 1.18.3 --local-testing --device-id=emulator-5554` par-dessus la
  version précédente : `firstInstallTime` inchangé, données conservées ;
- logcat : `FakeAssetPackService startDownload([soundtrack_pack])`, pack
  téléchargé et vérifié, `MusicPack: pack prêt`, **102** fichiers dans
  `files/assetpacks/soundtrack_pack/96/96/assets/music`, puis
  `AmbientMusic: ready … duration=180000` (lecture démarrée).
