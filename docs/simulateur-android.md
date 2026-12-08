# Simulateur Android de test

Le simulateur permet de tester l'APK debug sans téléphone branché, d'injecter
des sauvegardes, de piloter l'interface et de produire des captures d'écran.
Il peut tourner **sans fenêtre** : `adb` envoie les taps et les captures
directement au système Android, sans déplacer la souris du PC.

## Prérequis installés

- SDK Android : `%LOCALAPPDATA%\Android\Sdk`
- `platform-tools` et `emulator`
- image système `system-images;android-35;google_apis;x86_64`
- AVD **MarcheTest** (Pixel 7a, 1080 × 2400, 420 dpi, 4 Go de RAM)

Pour recréer l'AVD sur une autre machine :

```powershell
sdkmanager "platform-tools" "emulator" "system-images;android-35;google_apis;x86_64"
avdmanager create avd -n MarcheTest -k "system-images;android-35;google_apis;x86_64" -d pixel_7a --force
```

## Pilote

Le script `tools/android-emulator.ps1` encapsule les commandes utiles.

```powershell
# Démarrage sans fenêtre (aucune interférence avec la souris du PC)
pwsh tools/android-emulator.ps1 start -Headless

# État, arrêt
pwsh tools/android-emulator.ps1 status
pwsh tools/android-emulator.ps1 stop

# Installation de l'APK debug courant
pwsh tools/android-emulator.ps1 install -Apk android/app/build/outputs/apk/github/debug/app-github-debug.apk
pwsh tools/android-emulator.ps1 launch
pwsh tools/android-emulator.ps1 restart-app

# Langue de l'application (fr ou en)
pwsh tools/android-emulator.ps1 locale -Value fr

# Capture d'écran
pwsh tools/android-emulator.ps1 screenshot -Local docs/captures/ecran.png

# Sauvegarde complète des données de l'application
pwsh tools/android-emulator.ps1 pull-data -Local C:\Temp\marche-data

# Injection d'un fichier (l'application est arrêtée avant la copie)
pwsh tools/android-emulator.ps1 push-data -Local C:\Temp\game_state.json -Remote files/game_state.json

# Interaction sans souris
pwsh tools/android-emulator.ps1 tap -X 540 -Y 1400
pwsh tools/android-emulator.ps1 swipe -X 540 -Y 1800 -X2 540 -Y2 900 -Duration 300
pwsh tools/android-emulator.ps1 text -Value "bonjour"
pwsh tools/android-emulator.ps1 key -Value KEYCODE_BACK
```

Sans `-Headless`, le simulateur ouvre une fenêtre. Avec `-Headless`, il ajoute
`-no-window -no-audio` : la capture et les interactions restent identiques.

## Données de l'application

- état de jeu : `/data/data/com.brunothesatellite.idlesteprpg.debug/files/game_state.json`
- sauvegarde précédente : `.../files/game_state.bak.json`
- réglages : `.../shared_prefs/app_settings.xml`

Le paquet testé est `com.brunothesatellite.idlesteprpg.debug`. L'image
`google_apis` autorise `adb root`, ce qui permet de lire et d'écrire ces
fichiers. Le script remet le propriétaire et le contexte SELinux après chaque
copie.

## Remarques

- Le simulateur consomme du CPU et de la RAM même sans fenêtre (environ 4 Go
  pour l'AVD). L'arrêter avec `stop` quand il n'est plus utilisé.
- Les captures sont produites dans `/data/local/tmp` puis copiées, pour éviter
  les restrictions de `/sdcard` quand `adbd` tourne en root.
- Ne pas modifier les captures existantes sans demande explicite.
