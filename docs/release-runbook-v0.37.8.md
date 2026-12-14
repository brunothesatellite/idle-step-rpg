# Runbook de test v0.37.8

> Build local du 14/12/2026 pour test téléphone. **Rien n'est publié** : ni release GitHub, ni tag, ni envoi Play, ni PR.

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.8** ; `versionCode` : **106**
- `SAVE_VERSION` : **15** (inchangée)
- Notes de version : `docs/release-notes-v0.37.8.md`
- Détail équilibrage : `docs/plan-equilibrage-101-500.md` section 12

## Build validé

```powershell
$env:JAVA_HOME='C:\Users\bruno\AndroidTools\jdk21'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
cd android
.\gradlew.bat :app:testGithubDebugUnitTest :app:lintGithubDebug `
  :app:assembleGithubDebug :app:assembleGithubRelease `
  --console=plain --no-daemon
```

- Tests : **348 / 348**, 0 échec.
- Lint Android : OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 127), `check_hero_items.py` (315/315), `check_docs.py` OK.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.8.apk` | 131,5 Mo | `3F6B481A6455748C2437AB7ECF369454A2984264FFC7EC40F651A3B61B97A4DB` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.8-debug.apk` | 140,9 Mo | `543DF5C0E91EC9DC2422A7EB7EBE478583BA848235CE45450D73DFACD4B5D4B0` |

Copie locale prête : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.8\` avec `SHA256SUMS.txt`.

## Téléphone

- Pixel 7a : `36091JEHN02009`.
- Release et debug installés avec `adb install -r` (sauvegardes conservées).
- Versions vérifiées : `0.37.8` / `0.37.8-debug`, `versionCode 106`.

## À tester demain

1. **Release, paliers 169+** : rejouer quelques gardiens et vérifier le ressenti de létalité et le nombre de potions par gardien.
2. **Debug, paliers 30–50** : vérifier que les gardiens restent tendus mais moins consommateurs de potions, avec la ferveur de test habituelle.
3. Exporter les deux nouveaux rapports d'équilibrage : viser **1–2 potions par gardien vaincu** sur build normal, **≤ 1** sur build optimisé, un TTK gardien **15–20 s** et un win rate **70–85 %**.
4. Vérifier que les rations restent stables et que la sauvegarde se charge sans migration.
5. Continuer à ne pas juger les monstres normaux bas niveau sur ce lot : ils n'ont pas été modifiés.

## Publication (plus tard, après validation)

- Ne publier la release GitHub, le tag, l'AAB Play ou la PR vers `dev-android` qu'après validation explicite.
