# Bande son et Play Asset Delivery

> Documentation de la livraison de la bande son par **Play Asset Delivery
> (PAD)**. Le pack `soundtrack_pack` est en **`fast-follow`** depuis la branche
> `music-fast-follow`.
> Conception détaillée : `docs/fast-follow-musique.md`.
> Branche : `music-fast-follow` — base : `dev-android`.
> Dernière mise à jour : 2026-12-19.
>
> **Constat Play réel (0.37.15 à 0.37.17, 19/12/2026)** : le pack est livré et
> la musique jouée, mais la fiche Store affiche base + pack (132 Mo pour
> 0.37.17) et chaque mise à jour réinvalide/relivre le pack : ~113 à 132 Mo
> téléchargés à chaque release, alors que les 102 `.ogg` sont identiques octet
> pour octet. Play ne réutilise pas un asset pack inchangé entre versions ; le
> delta patching n'est ni garanti ni constaté.

## 1. Objectif

Sortir les 102 pistes d'ambiance (`.ogg`, ≈ 96,7 Mio) du téléchargement
bloquant de l'application Play et les livrer en **fast-follow**, tout en gardant
des APK GitHub (release et debug) autonomes et installables sans perte de
données. Le fast-follow n'empêche pas Play de retélécharger le pack à chaque
mise à jour de l'application.

## 2. Décisions

| Sujet | Décision |
|---|---|
| Type de pack | `fast-follow` : Play le télécharge automatiquement après l'installation et à chaque mise à jour. Il ne bloque pas l'installation, mais **compte dans la « Taille du téléchargement » de la fiche Store** (constaté : 132 Mo pour 0.37.17) et le pack est réinvalidé à chaque version. |
| Nom du module | `:soundtrack_pack`, `packName = "soundtrack_pack"` |
| Emplacement canonique | `android/soundtrack_pack/src/main/assets/music/` |
| Arborescence | on conserve `music/` : aucun chemin d'asset ne change |
| APK GitHub | la bande son du pack est réinjectée dans le source set `github` |
| AAB Play | la bande son n'existe que dans le pack |
| Code Kotlin | abstraction `MusicSource` : assets embarqués (github) ou pack Play (play) |
| Dépendance Play Core | `com.google.android.play:asset-delivery:2.3.0`, flavor `play` **uniquement** |
| Effets sonores | restent dans `:app` (`assets/audio/`, 348 Kio, SoundPool) |

## 3. Pourquoi fast-follow

Avec `install-time`, le pack est traité comme une partie de l'application : il
bloque l'installation et compte dans la taille du Store. Avec `fast-follow`,
Play le télécharge automatiquement après l'installation et après chaque mise à
jour, sans bloquer l'installation ni le lancement ; le jeu reste jouable sans
musique tant que le pack n'est pas prêt.

**Ce que fast-follow ne fait pas** (constaté sur 0.37.15 à 0.37.17) :

- le pack est invalidé et relivré à chaque version de l'application, même
  inchangé : ~113 à 132 Mo sont téléchargés à chaque release observée ;
- le pack est bien compté dans la « Taille du téléchargement » de la fiche
  Store (132 Mo pour 0.37.17 = base master ~34,6 Mio + asset slice ~96,7 Mio) ;
- le delta patching n'est pas garanti et n'a pas été constaté : les 102 `.ogg`
  sont identiques octet pour octet entre 0.37.15, 0.37.16 et 0.37.17.

Contreparties acceptées :

- la musique n'est pas garantie au tout premier lancement ;
- le téléchargement est piloté par Play (pas de contrôle fin de l'app sur le
  Wi-Fi ou le moment) ;
- l'app doit gérer les états « en cours / en attente Wi-Fi / prêt / erreur »
  et l'invalidation du pack après une mise à jour ;
- chaque mise à jour de l'application réinvalide le pack, même inchangé.

Historique : la 0.35.2 livrait le même pack en `install-time`. La 0.36.0 passe
en `fast-follow` ; l'ancien split install-time disparaît à la mise à jour et le
pack est réinvalidé/relivré à chaque version, pas seulement une fois.

## 4. Montage Gradle

Un asset pack n'est livré que par un **AAB** ; `assembleGithubRelease` et
`assembleGithubDebug` ignorent les `assetPacks`. Sans précaution, les APK
GitHub perdraient la musique.

Le module `:app` déclare donc :

```kotlin
assetPacks.add(":soundtrack_pack")

sourceSets {
    getByName("github") {
        assets.srcDir(rootProject.file("soundtrack_pack/src/main/assets"))
    }
}

dependencies {
    "playImplementation"("com.google.android.play:asset-delivery:2.3.0")
}
```

Le pack :

```kotlin
assetPack {
    packName.set("soundtrack_pack")
    dynamicDelivery {
        deliveryType.set("fast-follow")
    }
}
```

Résultat :

| Artefact | Musique |
|---|---|
| `assembleGithubDebug` / `assembleGithubRelease` | dans l'APK (`assets/music/`) |
| `bundlePlayRelease` / `bundlePlayDebug` | dans le split `soundtrack_pack` |
| `assemblePlay*` (APK local) | **absente** → tester via l'AAB uniquement |

## 5. Code Kotlin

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

`PlayAssetPackMusicSource` :

1. au démarrage, vérifie `AssetPackManager.getPackLocation("soundtrack_pack")` ;
2. si le pack est déjà téléchargé, utilise `assetsPath` ;
3. sinon, appelle `fetch(listOf("soundtrack_pack"))` et écoute
   `AssetPackStateUpdateListener` ;
4. expose la progression et l'état dans `status` ;
5. en cas de fallback `install-time` (rollback) ou de pack absent de Play,
   utilise `asset:///` si `assets.list("music")` répond.

`AmbientMusic` reçoit un `MusicSource` : sans pack prêt, il ne lit rien et ne
plante pas ; il démarre dès que le pack devient prêt, met la musique en pause si
le pack disparaît, et conserve biome, variantes, fondu et volume.

`GameViewModel` expose `musicStatus` et `retryMusicPack()` (bouton Réessayer).
Dans **Réglages → Musique**, une ligne discrète affiche l'état :

- « Téléchargement en attente… » ;
- « Téléchargement X % » ;
- « En attente du Wi-Fi » ;
- « Musiques indisponibles pour l'instant » + **Réessayer** ;
- rien quand tout est prêt.

Le jeu, l'onboarding et les autres écrans ne sont jamais bloqués.

## 6. Signature et données utilisateur

La clé de signature Play est la **clé release du dépôt** :

- certificat `CN=La Marche des Ames`, SHA-256
  `0F:1A:F2:6C:56:21:F0:AD:7A:AD:09:DB:BB:70:9C:52:99:E5:F0:88:52:2A:D7:BB:91:E2:C2:68:E1:67:8F:BE` ;
- APK GitHub et AAB Play partagent cette clé ; la mise à jour croisée Play ↔
  GitHub conserve les données ;
- le debug du téléphone utilise `.keystore/debug.keystore`
  (SHA-256 `B8:3E:40:69:…:3A:82`).

Règles :

- **jamais de désinstallation** sur un appareil physique (`allowBackup=false`,
  pas de sauvegarde cloud) ;
- mise à jour uniquement par `adb install -r` ou par Play, avec un
  `versionCode` supérieur ou égal ;
- `INSTALL_FAILED_UPDATE_INCOMPATIBLE` → arrêt, aucune donnée perdue, on
  diagnostique la signature.

## 7. Vérifications

Depuis `android/` avec JDK 21 :

```powershell
$env:JAVA_HOME="C:\Users\bruno\AndroidTools\jdk21"
.\gradlew.bat :app:testGithubDebugUnitTest :app:lintGithubDebug
.\gradlew.bat :app:assembleGithubDebug :app:assembleGithubRelease
.\gradlew.bat :app:bundlePlayDebug
```

Contrôles :

- APK GitHub debug et release : `assets/music/` = **102** entrées, signature
  attendue ;
- AAB Play : `soundtrack_pack/assets/music/` = **102**,
  `base/assets/music/` = **0** ;
- manifeste du pack : `dist:delivery` = **fast-follow** ;
- DEX de l'APK GitHub : aucune occurrence de
  `com/google/android/play/core/assetpacks` ;
- AVD : installation via `bundletool --local-testing`, appel `fetch`,
  progression, puis musique audible (`logcat -s AmbientMusic`) ;
- téléphone : `adb install -r` des APK release et debug, `firstInstallTime`
  inchangé, palier conservé, musique OK.

Le workflow `.github/workflows/android.yml` exécute les mêmes garde-fous :
pack = 102, base = 0, APK GitHub = 102, manifeste `fast-follow`, aucune classe
Play Core dans l'APK GitHub.

## 8. Points d'attention

- **Premier lancement** : la musique peut être absente quelques minutes ; le
  jeu reste jouable et l'état est visible dans les réglages.
- **Données mobiles** : fast-follow télécharge ~97 Mio sans action de
  l'utilisateur, après l'installation et **à chaque mise à jour** de
  l'application (réinvalidation). Constaté : ~113 à 132 Mo par release. Play
  gère la politique Wi-Fi. En cas de refus, l'état « En attente du Wi-Fi »
  reste affiché.
- **Espace libre** : prévoir la place du pack (~97 Mio) pendant le
  téléchargement. En cas d'espace insuffisant, Play signale une erreur et le
  bouton Réessayer permet de relancer.
- **Taille Play** : contrairement à l'hypothèse initiale, le pack fast-follow
  est compté dans la « Taille du téléchargement » de la fiche Store (132 Mo
  constatés pour 0.37.17) et chaque mise à jour relivre le pack.
- **Pas de réutilisation inter-versions** : Play ne conserve pas un pack
  inchangé d'une version de l'app à l'autre ; pour éviter de retélécharger la
  musique à chaque release, il faut sortir la musique du PAD (hébergement
  propre versionné et cache local).
- **APK Play local** (`assemblePlay*`) : sans musique, ne pas l'utiliser pour
  valider l'audio.
- **Play Core absent** (app non installée par Play) : le jeu reste jouable sans
  musique ; le fallback assets/erreur est prévu.
- **Arrêt/désinstallation** : ne jamais désinstaller pour contourner un
  conflit de signature.
- **Version** : tout envoi Play exige un `versionCode` supérieur à celui déjà
  publié.

## 9. Validation effectuée

Le 2026-12-13, branche `music-fast-follow`, JDK 21 :

- `:app:testGithubDebugUnitTest` : **326 tests**, 0 échec ;
- `:app:lintGithubDebug` : OK ;
- APK debug GitHub : `assets/music/` = **102** entrées, aucune occurrence de
  `com/google/android/play/core/assetpacks` dans les DEX ;
- AAB `playDebug` : `soundtrack_pack/assets/music/` = **102**,
  `base/assets/music/` = **0**, manifeste `fast-follow`,
  `REQUEST_INSTALL_PACKAGES` absent du manifeste de base ;
- AVD `MarcheTest` (Android 15) : installation par
  `bundletool 1.18.3 --local-testing` par-dessus la version précédente,
  `firstInstallTime` inchangé, données conservées ;
- logcat : `FakeAssetPackService startDownload([soundtrack_pack])`, pack prêt
  dans `files/assetpacks/soundtrack_pack/96/96/assets`, **102** fichiers,
  puis démarrage de la lecture (`AmbientMusic: ready … duration=180000`).

### Constat Play réel (0.37.15 à 0.37.17, 19/12/2026)

- la musique est bien livrée et jouée ;
- la fiche Store 0.37.17 affiche **132 Mo** de « Taille du téléchargement »
  (base master ~34,6 Mio + asset slice ~96,7 Mio) ;
- les 104 entrées de `soundtrack_pack/` sont identiques octet pour octet entre
  0.37.15, 0.37.16 et 0.37.17 ;
- chaque mise à jour réinvalide le pack et le relivre : ~113 à 132 Mo
  téléchargés à chaque release observée ;
- la validation locale AVD ne couvre pas ce comportement serveur.

## 10. Test Play interne

- 0.35.2 / `versionCode` 96 : pack `install-time` en production.
- Prochaine release : **0.36.0 / versionCode 97**.
- L'AAB 97 est testé en piste interne, vérifié sur un téléphone opt-in, puis
  promu en production progressive. Ne pas reconstruire l'AAB après upload.

## 11. Retour arrière

- Rebasculer `deliveryType` sur `install-time` : le code Play garde le fallback
  `asset:///` et continue de fonctionner ;
- ou revenir à `dev-android` : `git mv` du dossier `music/` vers
  `android/app/src/main/assets/`, retirer `include(":soundtrack_pack")`,
  `assetPacks`, le source set, le plugin et la dépendance `playImplementation`,
  puis supprimer le module et ce document.
