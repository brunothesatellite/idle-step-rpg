# Runbook de test v0.37.9

> Build local du 15/12/2026 prêt pour la connexion du téléphone. **Rien n'est publié et rien n'a encore été installé.**

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.9** ; `versionCode` : **107**
- `SAVE_VERSION` : **15** (inchangée) ; télémétrie **schéma 7**
- Notes de version : `docs/release-notes-v0.37.9.md`
- Détail équilibrage : `docs/plan-equilibrage-101-500.md` section 13

## Build validé

```powershell
$env:JAVA_HOME='C:\Users\bruno\AndroidTools\jdk21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
cd android
.\gradlew.bat :app:testGithubDebugUnitTest :app:lintGithubDebug `
  :app:assembleGithubDebug :app:assembleGithubRelease `
  --console=plain --no-daemon
```

- Tests : **357 / 357**, 0 échec (après rebase sur PR #11).
- Lint Android : OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` OK.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.9.apk` | 131,6 Mo | `7884B031836594032441F58D3980B6B03CA6916A5E8177FCF99A2AF20694BC01` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.9-debug.apk` | 145,0 Mo | `DB5EF34E8F1FDF4DEA4C65FB742B4EFEAA2B3CAAFB2C29AE47D6C205CD18F8F4` |

Copie locale prête : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.9\` avec `SHA256SUMS.txt`.

## Validation AVD (15/12/2026)

- Rebase propre de 0.37.9 sur `origin/analyse-equilibrage` (`9831bb6`, PR #11 incluse).
- AVD `MarcheTest` : installation debug OK, lancement OK, aucun crash.
- Overlay de victoire gardien (PR #11) affiché et bouton `CONTINUER` fonctionnel.
- Portail gardien : lignes `PV sans adaptation`, `adaptation ×…`, `DPS effectif` et `TTK estimé` affichées.
- Comparaison d'objets : `TTK gardien estimé`, delta `EHP`, `Effets réels` et alerte `Critique déjà au cap (75 %)` vérifiés sur un objet `PRÉCISION`.
- État AVD restauré après test.

## Installation quand le téléphone est connecté

```powershell
$adb='C:\Users\bruno\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$dest='C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.9'
& $adb -s 36091JEHN02009 install -r "$dest\La-Marche-des-Ames-v0.37.9.apk"
& $adb -s 36091JEHN02009 install -r "$dest\La-Marche-des-Ames-v0.37.9-debug.apk"
```

- Pixel 7a : `36091JEHN02009`. Les sauvegardes sont conservées par `-r`.
- **Ne pas installer tant que le téléphone n'est pas connecté / confirmé.**

## À tester sur téléphone

1. **Portail gardien (release)** : vérifier la ligne d'adaptation (PV sans adaptation, facteur ×…), le DPS effectif et le TTK estimé ; vérifier que les valeurs correspondent aux PV affichés.
2. **Comparaison d'objets** : ouvrir une pièce avec `PRÉCISION` ou `CHASSE` alors que la stat est au cap ; vérifier l'alerte de cap et le TTK gardien estimé avant/après.
3. **Gardiens F184+** : rejouer quelques gardiens et exporter un rapport release ; vérifier que le TTK ne descend pas sous 12 s, que l'ATQ produit un gain visible et que les potions restent dans la cible.
4. **Rapport schéma 7** : vérifier `baseStats`, `stats`, `bossDpsRatio`, `bossHpPower`, `bossEstimatedTtk`, `guardianHpPowerAvg`, `guardianEffectiveDpsGainPct` et le libellé `retries / vrai total`.
5. **Debug** : vérifier que les gardiens bas/moyen niveau ne sont pas devenus trop faciles via le genou 2,0 et que le TTK reste défendable.
6. **Monstres normaux** : vérifier l'absence de régression (la référence des monstres n'a pas changé).

## Publication

- Ne publier la release GitHub, le tag, l'AAB Play ou la PR vers `dev-android` qu'après validation explicite.
