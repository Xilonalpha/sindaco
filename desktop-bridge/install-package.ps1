$ErrorActionPreference='Stop'
$source=Join-Path $PSScriptRoot 'SindacoDesktop'
if (-not (Test-Path (Join-Path $source 'SindacoDesktop.exe'))) { throw 'Pacchetto compilato non trovato.' }
$destination=Join-Path $env:LOCALAPPDATA 'Sindaco\Package'
if (Test-Path $destination) { throw 'Chiudere Sindaco e rimuovere la precedente cartella Package prima di aggiornare.' }
New-Item -ItemType Directory -Path $destination -Force | Out-Null
Copy-Item -Path (Join-Path $source '*') -Destination $destination -Recurse -Force
$desktop=[Environment]::GetFolderPath('DesktopDirectory')
$shell=New-Object -ComObject WScript.Shell
$link=$shell.CreateShortcut((Join-Path $desktop 'Sindaco Desktop.lnk'))
$link.TargetPath=Join-Path $destination 'SindacoDesktop.exe'
$link.WorkingDirectory=$destination
$link.Save()
Write-Host 'Installazione completata. Tesseract italiano richiesto separatamente per OCR.'
