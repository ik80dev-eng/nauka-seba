# Odinstalowanie: Aplikacje Sebastiana
$dest    = Join-Path $env:LOCALAPPDATA 'Aplikacje Sebastiana'
$desktop = [Environment]::GetFolderPath('Desktop')
$start   = Join-Path ([Environment]::GetFolderPath('Programs')) 'Aplikacje Sebastiana'
foreach ($n in @('Angielski do skutku', 'Cechy podzielności', 'Tabliczka mnożenia', 'English he, she, it')) {
    Remove-Item -LiteralPath (Join-Path $desktop ($n + '.lnk')) -ErrorAction SilentlyContinue
}
Remove-Item -LiteralPath $start -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item -LiteralPath $dest  -Recurse -Force -ErrorAction SilentlyContinue
Write-Host 'Aplikacje Sebastiana zostały usunięte.' -ForegroundColor Green
Start-Sleep -Seconds 3
