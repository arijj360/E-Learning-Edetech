# Genere du trafic de lecture sur exam-content-service pour animer le dashboard Grafana.
# Exemple : .\generate-traffic.ps1 -Count 200
param(
    [int]$Count = 100,
    [int]$DelayMs = 200,
    [string]$BaseUrl = 'http://localhost:8082',
    [string]$Keycloak = 'http://localhost:8180',
    [string]$User = 'apprenant1'
)

$headers = @{}

# Renvoie le code HTTP, y compris pour les erreurs (0 = service injoignable)
function Get-Status([string]$Url) {
    try {
        [int](Invoke-WebRequest -Uri $Url -Headers $headers -UseBasicParsing -TimeoutSec 10).StatusCode
    } catch {
        if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 }
    }
}

$first = Get-Status "$BaseUrl/api/topics"
if ($first -eq 0) {
    Write-Host "Service injoignable : $BaseUrl" -ForegroundColor Red
    exit 1
}
if ($first -eq 401) {
    Write-Host 'Profil keycloak actif : un token est necessaire.'
    $secure = Read-Host "Mot de passe de $User" -AsSecureString
    $body = @{
        grant_type = 'password'
        client_id  = 'edetech-front'
        username   = $User
        password   = [Net.NetworkCredential]::new('', $secure).Password
    }
    try {
        $token = (Invoke-RestMethod -Method Post -Uri "$Keycloak/realms/edetech/protocol/openid-connect/token" -Body $body).access_token
    } catch {
        Write-Host "Token refuse : $($_.Exception.Message)" -ForegroundColor Red
        exit 1
    }
    $headers.Authorization = "Bearer $token"
}

# Combinaisons presentes dans les donnees de demo (DataLoader)
$topics = 'B1/FR', 'B2/FR', 'B1/EN', 'B2/EN', 'C1/EN'
$grids = 'B1/FR', 'B2/EN'
# Combinaisons absentes : provoquent des 404 ("de" est compte avec le tag language="other")
$missing = 'C2/EN', 'C2/FR', 'C1/FR', 'B1/de', 'B2/de'

$codes = @{}
for ($i = 1; $i -le $Count; $i++) {
    # 2 appels sur 3 pour les sujets, 1 sur 3 pour les grilles ; environ 1 sur 4 sans resultat
    $isGrid = $i % 3 -eq 0
    if ((Get-Random -Maximum 4) -eq 0) { $choice = Get-Random -InputObject $missing }
    elseif ($isGrid) { $choice = Get-Random -InputObject $grids }
    else { $choice = Get-Random -InputObject $topics }
    $level, $lang = $choice -split '/'
    if ($isGrid) { $url = "$BaseUrl/api/grids/${level}?lang=$lang" }
    else { $url = "$BaseUrl/api/topics/random?level=$level&lang=$lang" }
    $codes[(Get-Status $url)]++
    Write-Progress -Activity 'Trafic de demo' -Status "$i / $Count" -PercentComplete (100 * $i / $Count)
    Start-Sleep -Milliseconds $DelayMs
}
Write-Progress -Activity 'Trafic de demo' -Completed

Write-Host "$Count appels envoyes :"
foreach ($c in ($codes.Keys | Sort-Object)) { Write-Host "  HTTP $c : $($codes[$c])" }
Write-Host 'Les 404 sont normaux : ces niveaux ou langues n existent pas en base.'
