# Telecharge les modeles Vosk FR et EN (environ 40 Mo chacun) dans backend/record-service/models
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$models = Join-Path (Split-Path $PSScriptRoot -Parent) 'models'
New-Item -ItemType Directory -Force $models | Out-Null

foreach ($name in 'vosk-model-small-fr-0.22', 'vosk-model-small-en-us-0.15') {
    if (Test-Path (Join-Path $models $name)) { Write-Output "$name : deja present"; continue }
    $zip = Join-Path $models "$name.zip"
    Invoke-WebRequest "https://alphacephei.com/vosk/models/$name.zip" -OutFile $zip -UseBasicParsing
    Expand-Archive $zip -DestinationPath $models
    Remove-Item $zip
    Write-Output "$name : installe"
}
