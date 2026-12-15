# Runbook de release v0.37.7

> Préparation locale du 14/12/2026. **Rien n'est publié** : ni release GitHub, ni tag, ni envoi Play, ni PR vers `dev-android`.

## Références

- Branche : `analyse-equilibrage`
- Tête préparée : `7f841e2` (PR #9 incluse ; PR #8 et #10 déjà fusionnées)
- `versionName` : **0.37.7** ; `versionCode` : **105**
- `SAVE_VERSION` : **15** (migration v13/v14)
- Notes de version : `docs/release-notes-v0.37.7.md`
- Brouillon de PR : `docs/pr-analyse-equilibrage-dev-android.md`

## Build validé

```powershell
$env:JAVA_HOME='C:\Users\bruno\AndroidTools\jdk21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
cd android
.\gradlew.bat :app:testGithubDebugUnitTest :app:lintGithubDebug `
  :app:assembleGithubDebug :app:assembleGithubRelease :app:bundlePlayRelease `
  --console=plain --no-daemon
```

- Tests : **348 / 348**, 0 échec.
- Lint Android : OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 127), `check_hero_items.py` (315/315), `check_docs.py` OK.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.7.apk` | 131,5 Mo | `C217E67BFBEAE363F6478EF1A5ADD2EAFA1DB6D115518E9784B2E1D0CE3DF521` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.7-debug.apk` | 144,8 Mo | `6D8EC3EBBC35EA5EA20B4812C02070606A9C7CBF61DD848977448FB4B27A27F3` |
| AAB Play release | `La-Marche-des-Ames-v0.37.7.aab` | 110,4 Mo | `1490F7B5C7769DCBF31483781CC7D30F3C1EEA1F6F1C12AB4532B6CBB325F6E1` |

Copie locale prête : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.7\` avec `SHA256SUMS.txt`.

## Vérifications d'artefacts

- APK GitHub release : **102** fichiers `assets/music/`, aucune occurrence de `com/google/android/play/core/assetpacks` dans les DEX.
- AAB Play release : **102** fichiers `soundtrack_pack/assets/music/`, **0** dans `base/assets/music/`, manifeste du pack en `fast-follow`.
- APK release : `com.brunothesatellite.idlesteprpg`, `versionCode 105`, `versionName 0.37.7`.
- APK debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 105`, `versionName 0.37.7-debug`.

## Téléphone

- Pixel 7a : `36091JEHN02009`.
- Release et debug installés avec `adb install -r` (sauvegardes conservées).
- Debug lancée. Aucun APK n'a été publié.

## À tester avant publication

1. Pause en combat de gardien : buffs et cooldowns de soin figés ; reprise correcte.
2. Utilisation depuis **Inventaire > Consommables** : les timers repartent après reprise.
3. Ferveur : décroît au rythme réel (2 h de grâce puis −1 / 3 min) même en pause/fermé, rattrapage à la reprise.
4. Camp interdit pendant un combat de gardien (bouton grisé + toast).
5. Filtre `NON IDENTIFIÉ` dans l'inventaire et le coffre (`NON ID.` à grande taille).
6. Portail de farm : `ENGAGER ET AVANCER` / `ENGAGER (FARM)` / `CONTINUER LE FARM`.
7. Rapport d'équilibrage debug : `normalHpLossPct` < 30 %, `normalTtk` < 4 s, rations > 0.
8. Vérifier la sauvegarde après migration v13/v14 → v15.

## Publication GitHub (à faire seulement après validation)

```powershell
# Remplacer OWNER/REPO si besoin ; ne pas exécuter avant validation utilisateur.
gh release create v0.37.7 `
  "C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.7\La-Marche-des-Ames-v0.37.7.apk" `
  "C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.7\La-Marche-des-Ames-v0.37.7.aab" `
  --title "DungeonStep - La Marche des Ames v0.37.7" `
  --notes-file "docs/release-notes-v0.37.7.md" `
  --target analyse-equilibrage
```

## Publication Play (à faire seulement après validation)

- Uploader `La-Marche-des-Ames-v0.37.7.aab` (Play App Bundle, `versionCode 105`).
- Utiliser les notes de version FR/EN de `docs/release-notes-v0.37.7.md`.
- Vérifier le pack `soundtrack_pack` en `fast-follow` après upload.
- Déploiement en test interne d'abord ; ne pas publier en production sans validation.

## Fusion vers `dev-android`

- Ouvrir la PR `analyse-equilibrage` → `dev-android` uniquement après validation téléphone.
- Ne pas rebaser ni force-pousser `analyse-equilibrage`.
- Mettre à jour `docs/historique-releases.md` après publication effective de la release.
