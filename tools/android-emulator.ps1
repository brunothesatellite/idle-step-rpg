# Pilote le simulateur Android de test (AVD MarcheTest).
# Exemples :
#   pwsh tools/android-emulator.ps1 start
#   pwsh tools/android-emulator.ps1 status
#   pwsh tools/android-emulator.ps1 install
#   pwsh tools/android-emulator.ps1 launch
#   pwsh tools/android-emulator.ps1 screenshot -Local docs/captures/ecran.png
#   pwsh tools/android-emulator.ps1 pull-data -Local C:\Temp\marche-data
#   pwsh tools/android-emulator.ps1 push-data -Local C:\Temp\game_state.json -Remote files/game_state.json
#   pwsh tools/android-emulator.ps1 tap -X 540 -Y 1400
#   pwsh tools/android-emulator.ps1 text -Value "bonjour"
#   pwsh tools/android-emulator.ps1 locale -Value fr
[CmdletBinding()]
param(
    [Parameter(Position = 0, Mandatory = $true)]
    [ValidateSet(
        'start', 'stop', 'status', 'install', 'launch', 'stop-app', 'restart-app',
        'screenshot', 'pull-data', 'push-data', 'tap', 'swipe', 'text', 'key',
        'shell', 'clear-data', 'logcat', 'locale'
    )]
    [string]$Action,

    [string]$Avd = 'MarcheTest',
    [string]$Package = 'com.brunothesatellite.idlesteprpg.debug',
    [string]$Apk = '',
    [string]$Local = '',
    [string]$Remote = '',
    [int]$X = -1,
    [int]$Y = -1,
    [int]$X2 = -1,
    [int]$Y2 = -1,
    [int]$Duration = 300,
    [string]$Value = '',
    [switch]$Headless
)

$ErrorActionPreference = 'Stop'

function Get-SdkRoot {
    if ($env:ANDROID_SDK_ROOT) { return $env:ANDROID_SDK_ROOT }
    if ($env:ANDROID_HOME) { return $env:ANDROID_HOME }
    return Join-Path $env:LOCALAPPDATA 'Android\Sdk'
}

$sdk = Get-SdkRoot
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulator = Join-Path $sdk 'emulator\emulator.exe'
$repo = Split-Path $PSScriptRoot -Parent

if (-not (Test-Path $adb)) { throw "adb introuvable : $adb" }

function Get-EmulatorSerial {
    $line = & $adb devices | Select-String '^emulator-\d+\s+device' | Select-Object -First 1
    if (-not $line) { throw "Aucun simulateur démarré. Lancez : pwsh tools/android-emulator.ps1 start" }
    return ($line.Line -split '\s+')[0]
}

function Wait-Boot([string]$Serial, [int]$TimeoutSeconds = 300) {
    & $adb -s $Serial wait-for-device | Out-Null
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $boot = (& $adb -s $Serial shell getprop sys.boot_completed 2>$null)
        if ($boot -and $boot.Trim() -eq '1') { return }
        Start-Sleep -Seconds 2
    }
    throw "Le simulateur n'a pas fini de démarrer en $TimeoutSeconds s."
}

function Resolve-Activity([string]$Serial) {
    $resolved = & $adb -s $Serial shell cmd package resolve-activity --brief $Package 2>$null |
        Where-Object { $_ -match '/' } | Select-Object -Last 1
    if (-not $resolved) { throw "Activité introuvable pour $Package. L'APK est-il installé ?" }
    return $resolved.Trim()
}

switch ($Action) {
    'start' {
        $running = & $adb devices | Select-String '^emulator-\d+\s+device'
        if ($running) {
            $serial = ($running[0].Line -split '\s+')[0]
            Write-Host "Simulateur déjà démarré : $serial"
            break
        }
        if (-not (Test-Path $emulator)) { throw "emulator.exe introuvable : $emulator" }
        $logDir = Join-Path $env:LOCALAPPDATA 'Temp'
        $outLog = Join-Path $logDir "marche-emulator-$Avd.out.log"
        $errLog = Join-Path $logDir "marche-emulator-$Avd.err.log"
        $emulatorArgs = @('-avd', $Avd, '-no-snapshot', '-no-boot-anim', '-gpu', 'swiftshader_indirect')
        if ($Headless) { $emulatorArgs += @('-no-window', '-no-audio') }
        $process = Start-Process -FilePath $emulator -ArgumentList $emulatorArgs `
            -RedirectStandardOutput $outLog -RedirectStandardError $errLog -PassThru
        $mode = if ($Headless) { 'sans fenêtre' } else { 'avec fenêtre' }
        Write-Host "Démarrage de l'AVD $Avd $mode (PID $($process.Id))…"
        $serial = $null
        $deadline = (Get-Date).AddSeconds(120)
        while (-not $serial -and (Get-Date) -lt $deadline) {
            Start-Sleep -Seconds 2
            $line = & $adb devices | Select-String '^emulator-\d+\s+(device|offline)' | Select-Object -First 1
            if ($line) { $serial = ($line.Line -split '\s+')[0] }
        }
        if (-not $serial) { throw "Le simulateur n'a pas été détecté par adb. Voir $errLog" }
        Wait-Boot -Serial $serial
        Write-Host "Simulateur prêt : $serial (log : $outLog)"
    }

    'stop' {
        $serial = Get-EmulatorSerial
        & $adb -s $serial emu kill | Out-Null
        Write-Host "Arrêt demandé pour $serial."
    }

    'status' {
        $lines = & $adb devices -l
        $lines | ForEach-Object { Write-Host $_ }
        $serial = ($lines | Select-String '^emulator-\d+\s+device' | Select-Object -First 1)
        if ($serial) {
            $s = ($serial.Line -split '\s+')[0]
            $boot = (& $adb -s $s shell getprop sys.boot_completed 2>$null)
            Write-Host "boot_completed=$($boot.Trim())"
            $version = & $adb -s $s shell dumpsys package $Package 2>$null |
                Select-String 'versionName=' | Select-Object -First 1
            if ($version) { Write-Host $version.Line.Trim() }
        }
    }

    'install' {
        if (-not $Apk) { $Apk = Join-Path $repo 'android\app\build\outputs\apk\debug\app-debug.apk' }
        if (-not (Test-Path $Apk)) { throw "APK introuvable : $Apk" }
        $serial = Get-EmulatorSerial
        & $adb -s $serial install -r $Apk
    }

    'launch' {
        $serial = Get-EmulatorSerial
        $activity = Resolve-Activity -Serial $serial
        & $adb -s $serial shell am start -n $activity | Out-Null
        Write-Host "Lancé : $activity"
    }

    'stop-app' {
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell am force-stop $Package | Out-Null
        Write-Host "Application arrêtée : $Package"
    }

    'restart-app' {
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell am force-stop $Package | Out-Null
        $activity = Resolve-Activity -Serial $serial
        & $adb -s $serial shell am start -n $activity | Out-Null
        Write-Host "Relancé : $activity"
    }

    'screenshot' {
        $serial = Get-EmulatorSerial
        if (-not $Local) {
            $Local = Join-Path $env:TEMP ("marche-{0}.png" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
        }
        $parent = Split-Path -Parent $Local
        if ($parent -and -not (Test-Path $parent)) { New-Item -ItemType Directory -Path $parent | Out-Null }
        $remoteShot = '/data/local/tmp/marche-screen.png'
        & $adb -s $serial shell screencap -p $remoteShot | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Échec de la capture d'écran sur le simulateur." }
        & $adb -s $serial pull $remoteShot $Local | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Échec du transfert de la capture vers $Local" }
        & $adb -s $serial shell rm -f $remoteShot | Out-Null
        Write-Host "Capture : $Local"
    }

    'pull-data' {
        $serial = Get-EmulatorSerial
        & $adb -s $serial root 2>$null | Out-Null
        Start-Sleep -Seconds 2
        if (-not $Local) {
            $Local = Join-Path $env:TEMP ("marche-data-{0}" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
        }
        if (-not (Test-Path $Local)) { New-Item -ItemType Directory -Path $Local | Out-Null }
        & $adb -s $serial pull "/data/data/$Package/." $Local
        Write-Host "Données copiées dans : $Local"
    }

    'push-data' {
        if (-not $Local) { throw "-Local est obligatoire (fichier ou dossier à copier)." }
        if (-not $Remote) { throw "-Remote est obligatoire (ex. files/game_state.json)." }
        if (-not (Test-Path $Local)) { throw "Source introuvable : $Local" }
        $serial = Get-EmulatorSerial
        & $adb -s $serial root 2>$null | Out-Null
        Start-Sleep -Seconds 2
        & $adb -s $serial shell am force-stop $Package | Out-Null
        if ($Remote.StartsWith('/')) { $target = $Remote } else { $target = "/data/data/$Package/$Remote" }
        & $adb -s $serial push $Local $target
        $uid = (& $adb -s $serial shell stat -c %u "/data/data/$Package").Trim()
        if ($uid) {
            & $adb -s $serial shell "chown -R ${uid}:${uid} '$target'" | Out-Null
            & $adb -s $serial shell "restorecon -R '$target'" | Out-Null
        }
        Write-Host "Copié vers : $target (propriétaire uid=$uid)"
    }

    'tap' {
        if ($X -lt 0 -or $Y -lt 0) { throw "-X et -Y sont obligatoires." }
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell input tap $X $Y | Out-Null
    }

    'swipe' {
        if ($X -lt 0 -or $Y -lt 0 -or $X2 -lt 0 -or $Y2 -lt 0) { throw "-X -Y -X2 -Y2 sont obligatoires." }
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell input swipe $X $Y $X2 $Y2 $Duration | Out-Null
    }

    'text' {
        if (-not $Value) { throw "-Value est obligatoire." }
        $serial = Get-EmulatorSerial
        $escaped = $Value.Replace(' ', '%s')
        & $adb -s $serial shell input text $escaped | Out-Null
    }

    'key' {
        if (-not $Value) { throw "-Value est obligatoire (ex. KEYCODE_BACK ou 4)." }
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell input keyevent $Value | Out-Null
    }

    'shell' {
        if (-not $Value) { throw "-Value est obligatoire." }
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell $Value
    }

    'clear-data' {
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell pm clear $Package
    }

    'logcat' {
        $serial = Get-EmulatorSerial
        & $adb -s $serial logcat -d -v time | Select-Object -Last 200
    }

    'locale' {
        if (-not $Value) { throw "-Value est obligatoire (fr ou en)." }
        $serial = Get-EmulatorSerial
        & $adb -s $serial shell cmd locale set-app-locales $Package --locales $Value | Out-Null
        & $adb -s $serial shell am force-stop $Package | Out-Null
        $activity = Resolve-Activity -Serial $serial
        & $adb -s $serial shell am start -n $activity | Out-Null
        Write-Host "Langue de $Package : $Value"
    }
}
