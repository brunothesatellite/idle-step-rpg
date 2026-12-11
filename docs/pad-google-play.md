# Bande son et Play Asset Delivery

> Plan et documentation de la migration de la bande son vers un module
> **Play Asset Delivery (PAD)** de type `install-time`.
> Branche : `pad-google-play` — base : `dev-android`.
> Dernière mise à jour : 2026-12-11.

## 1. Objectif

Sortir les 102 pistes d'ambiance (`.ogg`, ≈ 96,7 Mio) du module de base pour
éviter de les retélécharger à chaque mise à jour Play, tout en gardant des APK
GitHub (release et debug) autonomes et installables sans perte de données.

## 2. Décisions

| Sujet | Décision |
|---|---|
| Type de pack | `install-time` : disponible dès le lancement, aucun code Play Core |
| Nom du module | `:soundtrack_pack`, `packName = "soundtrack_pack"` |
| Emplacement canonique | `android/soundtrack_pack/src/main/assets/music/` |
| Arborescence | on conserve `music/` : aucun chemin d'asset ne change |
| APK GitHub | la bande son du pack est réinjectée dans le source set `github` |
| AAB Play | la bande son n'existe que dans le pack |
| Code Kotlin | **aucun changement** (`asset:///music/...` fonctionne tel quel) |
| Effets sonores | restent dans `:app` (`assets/audio/`, 348 Kio, SoundPool) |

## 3. Pourquoi ce montage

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
```

Résultat :

| Artefact | Musique |
|---|---|
| `assembleGithubDebug` / `assembleGithubRelease` | dans l'APK (`assets/music/`) |
| `bundlePlayRelease` / `bundlePlayDebug` | dans le split `soundtrack_pack` |
| `assemblePlay*` (APK local) | **absente** → tester via l'AAB uniquement |

## 4. Signature et données utilisateur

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

## 5. Modifications

- `android/soundtrack_pack/build.gradle.kts` (nouveau module) ;
- déplacement des 102 `.ogg` (`git mv`) vers le module ;
- `android/settings.gradle.kts` : `include(":soundtrack_pack")` ;
- `android/build.gradle.kts` : plugin `com.android.asset-pack` (AGP 8.10.1) ;
- `android/app/build.gradle.kts` : `assetPacks` + source set `github` ;
- `tools/generate_music.py` : écrit dans le module pack ;
- `ModelTest.everyGameplayAssetExists` : cherche la musique dans le pack ;
- `tools/stats/generate_stats.py` : comptabilise le pack et les entrées
  `soundtrack_pack/assets/music/` de l'AAB ;
- `LICENSES.md`, `assets/CREDITS.md` : chemins mis à jour ;
- `playstore/05-distribution/README.md` : variante Play, PAD et test ;
- `.opencode/agents/release.md` : contrôles PAD à chaque release ;
- `.github/workflows/android.yml` : garde-fou « pack présent, base sans
  musique, APK avec musique ».

## 6. Vérifications

Depuis `android/` avec JDK 21 :

```powershell
$env:JAVA_HOME="C:\Users\bruno\AndroidTools\jdk21"
.\gradlew.bat :app:testGithubDebugUnitTest :app:lintGithubDebug
.\gradlew.bat :app:assembleGithubDebug :app:assembleGithubRelease
.\gradlew.bat :app:bundlePlayDebug
```

Contrôles :

- APK debug et release : `assets/music/` = 102 entrées, signature attendue ;
- AAB Play : `soundtrack_pack/assets/music/` = 102, `base/assets/music/` = 0 ;
- manifeste du pack : `dist:delivery` = `install-time` ;
- AVD : installation via `bundletool --local-testing`, musique audible
  (`logcat -s AmbientMusic`) ;
- téléphone : `adb install -r` des APK release et debug, `firstInstallTime`
  inchangé, palier conservé, musique OK.

## 7. Points d'attention

- **Première mise à jour Play** : le pack est nouveau, les ~97 Mio sont
  téléchargés une fois ; les mises à jour suivantes ne prennent que les
  différences (delta patching).
- **Espace libre** : `install-time` demande environ 2× la taille du pack
  (~200 Mo) pendant l'installation/mise à jour. En cas d'espace insuffisant,
  Play garde l'ancienne version (pas de perte).
- **Taille Play** : le pack compte dans la taille affichée, comme la musique
  actuelle.
- **APK Play local** (`assemblePlay*`) : sans musique, ne pas l'utiliser pour
  valider l'audio.
- **Arrêt/désinstallation** : ne jamais désinstaller pour contourner un
  conflit de signature.
- **Version** : tout envoi Play exige un `versionCode` supérieur à celui déjà
  publié.

## 8. Validation effectuée

Le 2026-12-11, branche `pad-google-play`, JDK 21 :

- `:app:testGithubDebugUnitTest` : **326 tests**, 0 échec ;
- `:app:lintGithubDebug` : OK ;
- APK debug et release : `assets/music/` = **102** entrées, signatures
  `B8:3E:…` (debug) et `0F:1A:…` (release) ;
- AAB `playDebug` : `soundtrack_pack/assets/music/` = **102**,
  `base/assets/music/` = **0**, manifeste `install-time` ;
- AVD `MarcheTest` : installation via `bundletool --local-testing`, split
  `split_soundtrack_pack.apk` présent, musique `ready` dans logcat, données
  conservées ;
- téléphone Pixel 7a : APK release et debug installés avec `adb install -r`,
  `firstInstallTime` inchangé, palier conservé, musique jouée et **confirmée à
  l'écoute par l'utilisateur** sur les deux variantes.

## 9. Test Play interne (versionCode 95)

Le `versionCode` 95 est un **build de validation** uploadé en test interne avec
`versionName` 0.35.1 (version déjà publiée et taguée en v0.35.1).

- une fois uploadé, le code 95 est consommé et ne peut plus être réutilisé ;
- il ne peut pas servir de release de production : le `versionName` 0.35.1 est
  déjà celui de la production et de la release v0.35.1 ;
- la release propre repart donc d'un `versionCode` **96** et d'un nouveau
  `versionName` (0.35.2), construit depuis le commit de release sur `main` ;
- l'AAB 96 est testé en interne puis promu en production (ne pas le
  reconstruire après upload).

## 10. Retour arrière

- Rebasculer sur `dev-android` ;
- `git mv` du dossier `music/` vers `android/app/src/main/assets/` ;
- retirer `include(":soundtrack_pack")`, `assetPacks`, le source set et le
  plugin ;
- supprimer le module et ce document.
