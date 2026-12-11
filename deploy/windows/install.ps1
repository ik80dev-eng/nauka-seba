# Instalator: Aplikacje Sebastiana (repozytorium nauka-seba)
# Uruchamiaj przez INSTALUJ.bat. Kopiuje aplikacje z folderu apps/ i tworzy skróty (Microsoft Edge w trybie aplikacji).
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repo = Split-Path -Parent (Split-Path -Parent $here)
$dest = Join-Path $env:LOCALAPPDATA 'Aplikacje Sebastiana'

Write-Host ''
Write-Host '  Instaluję Aplikacje Sebastiana...' -ForegroundColor Cyan

$edge = $null
foreach ($k in @('HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\msedge.exe',
                 'HKCU:\SOFTWARE\Microsoft\Windows\CurrentVersion\App Paths\msedge.exe')) {
    try { $edge = (Get-ItemProperty -Path $k -ErrorAction Stop).'(default)' } catch {}
    if ($edge -and (Test-Path $edge)) { break } else { $edge = $null }
}
if (-not $edge) {
    foreach ($p in @("${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
                     "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe",
                     "$env:LOCALAPPDATA\Microsoft\Edge\Application\msedge.exe")) {
        if (Test-Path $p) { $edge = $p; break }
    }
}
if (-not $edge) { Write-Host '  Nie znalazłem Microsoft Edge. Zainstaluj go i uruchom instalator ponownie.' -ForegroundColor Red; exit 1 }

# Lista aplikacji: folder w apps/, nazwa skrótu, ikona
$apps = @(
    @{ Dir = 'angielski'; Name = 'Angielski do skutku';  Icon = 'angielski.ico' },
    @{ Dir = 'podzielnosc'; Name = 'Cechy podzielności'; Icon = 'podzielnosc.ico' },
    @{ Dir = 'tabliczka'; Name = 'Tabliczka mnożenia';   Icon = 'tabliczka.ico' },
    @{ Dir = 'he-she-it'; Name = 'English he, she, it';  Icon = 'english.ico' }
)

New-Item -ItemType Directory -Force -Path $dest | Out-Null
$ws      = New-Object -ComObject WScript.Shell
$desktop = [Environment]::GetFolderPath('Desktop')
$start   = Join-Path ([Environment]::GetFolderPath('Programs')) 'Aplikacje Sebastiana'
New-Item -ItemType Directory -Force -Path $start | Out-Null

# R-72: wspólny motyw (klocki i bloki) — aplikacje wczytują go z ..\wspolne\motyw.css
New-Item -ItemType Directory -Force -Path (Join-Path $dest 'wspolne') | Out-Null
Copy-Item -Path (Join-Path $repo 'apps\wspolne\motyw.css'), (Join-Path $repo 'apps\wspolne\motyw.js') -Destination (Join-Path $dest 'wspolne') -Force -ErrorAction SilentlyContinue

foreach ($a in $apps) {
    $srcFile = Join-Path $repo ("apps\" + $a.Dir + "\index.html")
    if (-not (Test-Path $srcFile)) { Write-Host "  Brak pliku: $srcFile" -ForegroundColor Yellow; continue }
    $appDir = Join-Path $dest $a.Dir
    New-Item -ItemType Directory -Force -Path $appDir | Out-Null
    Copy-Item -Path $srcFile -Destination $appDir -Force
    Copy-Item -Path (Join-Path $here $a.Icon) -Destination $appDir -Force
    $url = ([System.Uri](Join-Path $appDir 'index.html')).AbsoluteUri
    foreach ($dir in @($desktop, $start)) {
        $lnk = $ws.CreateShortcut((Join-Path $dir ($a.Name + '.lnk')))
        $lnk.TargetPath       = $edge
        $lnk.Arguments        = "--app=`"$url`" --window-size=1200,860"
        $lnk.IconLocation     = (Join-Path $appDir $a.Icon)
        $lnk.WorkingDirectory = $appDir
        $lnk.Description      = $a.Name
        $lnk.Save()
    }
    Write-Host "  Zainstalowano: $($a.Name)"
}
Copy-Item -Path (Join-Path $here 'uninstall.ps1') -Destination $dest -Force
Get-ChildItem -Path $dest -Recurse | Unblock-File -ErrorAction SilentlyContinue

$u = $ws.CreateShortcut((Join-Path $start 'Odinstaluj Aplikacje Sebastiana.lnk'))
$u.TargetPath = "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe"
$u.Arguments  = "-NoProfile -ExecutionPolicy Bypass -File `"$(Join-Path $dest 'uninstall.ps1')`""
$u.Save()

Write-Host ''
Write-Host '  Gotowe! Ikony są na pulpicie i w menu Start (folder „Aplikacje Sebastiana”).' -ForegroundColor Green
Write-Host '  Ponowne uruchomienie instalatora aktualizuje aplikacje; postęp zostaje.' -ForegroundColor Green
Write-Host ''
