$ErrorActionPreference='Stop'
$source=Join-Path $PSScriptRoot 'SindacoDesktop'
if (-not (Test-Path (Join-Path $source 'SindacoDesktop.exe'))) { throw 'Pacchetto compilato non trovato.' }
if (Get-Process SindacoDesktop -ErrorAction SilentlyContinue) { throw 'Chiudere Sindaco Desktop prima di aggiornare.' }
$base=Join-Path $env:LOCALAPPDATA 'Sindaco'
$destination=Join-Path $base 'Package'
$stage=Join-Path $base ('Stage-'+[Guid]::NewGuid().ToString())
$backup=Join-Path $base ('Backup-'+[Guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $stage -Force | Out-Null
try {
 Copy-Item -Path (Join-Path $source '*') -Destination $stage -Recurse -Force
 if (-not (Test-Path (Join-Path $stage 'SindacoDesktop.exe'))) { throw 'Copia incompleta.' }
 if (Test-Path $destination) { Move-Item -LiteralPath $destination -Destination $backup }
 try {
  Move-Item -LiteralPath $stage -Destination $destination
 } catch {
  if (Test-Path $backup) { Move-Item -LiteralPath $backup -Destination $destination }
  throw
 }
 $desktop=[Environment]::GetFolderPath('DesktopDirectory')
 $shell=New-Object -ComObject WScript.Shell
 $link=$shell.CreateShortcut((Join-Path $desktop 'Sindaco Desktop.lnk'))
 $link.TargetPath=Join-Path $destination 'SindacoDesktop.exe'
 $link.WorkingDirectory=$destination
 $link.Save()
 Write-Host 'Installazione completata. Tesseract italiano richiesto separatamente per OCR.'
 if (Test-Path $backup) { Write-Host "Versione precedente conservata: $backup" }
} finally {
 if (Test-Path $stage) { Remove-Item -LiteralPath $stage -Recurse -Force }
}
