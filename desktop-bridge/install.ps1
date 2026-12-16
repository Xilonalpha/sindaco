param([Parameter(Mandatory=$true)][string]$Origin)
$ErrorActionPreference = 'Stop'
$uri = [Uri]$Origin
if ($uri.Scheme -ne 'https' -or $uri.GetLeftPart([UriPartial]::Authority) -ne $Origin -or $uri.UserInfo) { throw 'Origine HTTPS non valida' }
$install = Join-Path $env:LOCALAPPDATA 'Sindaco\Desktop'
$root = Join-Path $HOME 'Sindaco\Pratiche'
foreach ($folder in @($install,$root,(Join-Path $root 'Modelli'),(Join-Path $root 'Configurazione'),(Join-Path $root 'Generati'),(Join-Path $root 'Scansioni'))) {
 New-Item -ItemType Directory -Force -Path $folder | Out-Null
}
if (-not (Get-Command py -ErrorAction SilentlyContinue)) { throw 'Installare Python 3.12 per Windows prima di continuare.' }
& py -3.12 -m venv (Join-Path $install 'venv')
if ($LASTEXITCODE -ne 0) { throw 'Creazione ambiente Python fallita' }
$python = Join-Path $install 'venv\Scripts\python.exe'
Get-ChildItem -LiteralPath $PSScriptRoot -Filter '*.py' -File | Copy-Item -Destination $install -Force
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'requirements.txt') -Destination $install -Force
& $python -m pip install -r (Join-Path $install 'requirements.txt')
if ($LASTEXITCODE -ne 0) { throw 'Installazione dipendenze fallita' }
& $python -m compileall -q $install
if ($LASTEXITCODE -ne 0) { throw 'Verifica codice fallita' }
$desktop = [Environment]::GetFolderPath('DesktopDirectory')
$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut((Join-Path $desktop 'Sindaco Desktop.lnk'))
$shortcut.TargetPath = $python
$shortcut.Arguments = '"' + (Join-Path $install 'server.py') + '" --origin "' + $Origin + '"'
$shortcut.WorkingDirectory = $install
$shortcut.Save()
$shortcut = $shell.CreateShortcut((Join-Path $desktop 'Sindaco Scansione.lnk'))
$shortcut.TargetPath = Join-Path $install 'venv\Scripts\pythonw.exe'
$shortcut.Arguments = '"' + (Join-Path $install 'scan_review.py') + '"'
$shortcut.WorkingDirectory = $install
$shortcut.Save()
if (Get-Command tesseract -ErrorAction SilentlyContinue) {
 $languages = & tesseract --list-langs
 if ($languages -notcontains 'ita') { Write-Warning 'Installare il pacchetto OCR italiano (ita).' }
} else { Write-Warning 'Installare Tesseract OCR e aggiungerlo al PATH per usare lo scanner OCR.' }
Write-Host 'Sindaco Desktop installato. Configurare i modelli approvati prima di generare pratiche.'
