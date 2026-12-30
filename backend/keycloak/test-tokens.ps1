# Teste les tokens Keycloak et les roles, en direct (8082) et via la gateway (8089).
# Prerequis : realm importe, gateway et exam-content-service lances avec le profil "keycloak".
param(
    [string]$Keycloak = 'http://localhost:8180',
    [string]$Direct   = 'http://localhost:8082',
    [string]$Gateway  = 'http://localhost:8089/exam-content'
)

function Get-Token([string]$User) {
    $secure = Read-Host "Mot de passe de $User" -AsSecureString
    $body = @{
        grant_type = 'password'
        client_id  = 'edetech-front'
        username   = $User
        password   = [Net.NetworkCredential]::new('', $secure).Password
    }
    try {
        (Invoke-RestMethod -Method Post -Uri "$Keycloak/realms/edetech/protocol/openid-connect/token" -Body $body).access_token
    } catch {
        Write-Host "Impossible d'obtenir un token pour ${User} : $($_.Exception.Message)" -ForegroundColor Red
        exit 1
    }
}

# Renvoie le code HTTP et le contenu, y compris pour les erreurs 4xx/5xx (0 = service injoignable)
function Invoke-Api([string]$Method, [string]$Url, [string]$Token, [string]$Body) {
    $p = @{ Method = $Method; Uri = $Url; UseBasicParsing = $true; TimeoutSec = 15; Headers = @{} }
    if ($Token) { $p.Headers.Authorization = "Bearer $Token" }
    if ($Body)  { $p.Body = $Body; $p.ContentType = 'application/json' }
    try {
        $r = Invoke-WebRequest @p
        [pscustomobject]@{ Code = [int]$r.StatusCode; Content = $r.Content }
    } catch {
        $code = 0
        if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
        [pscustomobject]@{ Code = $code; Content = $null }
    }
}

$formateur = Get-Token 'formateur1'
$apprenant = Get-Token 'apprenant1'

$topic = '{"title":"Test Keycloak","prompt":"Sujet cree par test-tokens.ps1","level":"B2","language":"en","format":"MONOLOGUE","preparationTimeMin":5}'
$results = foreach ($target in @(@('Direct', $Direct), @('Gateway', $Gateway))) {
    $name, $base = $target
    $random = "$base/api/topics/random?level=B2&lang=EN"
    $tests = @(
        @('GET sans token',       'GET',  $random,            '',         '',     @(401)),
        @('GET token apprenant',  'GET',  $random,            $apprenant, '',     @(200)),
        @('POST token apprenant', 'POST', "$base/api/topics", $apprenant, $topic, @(403)),
        @('POST token formateur', 'POST', "$base/api/topics", $formateur, $topic, @(200, 201))
    )
    foreach ($t in $tests) {
        $r = Invoke-Api $t[1] $t[2] $t[3] $t[4]
        [pscustomobject]@{
            Cible    = $name
            Test     = $t[0]
            Attendu  = $t[5] -join ' ou '
            Obtenu   = $r.Code
            Resultat = if ($t[5] -contains $r.Code) { 'OK' } else { 'KO' }
        }
        # Supprime le sujet de test qui vient d'etre cree
        if ($t[1] -eq 'POST' -and $r.Code -in 200, 201) {
            $id = ($r.Content | ConvertFrom-Json).id
            $null = Invoke-Api 'DELETE' "$base/api/topics/$id" $formateur ''
        }
    }
}

$results | Format-Table -AutoSize
$ko = @($results | Where-Object Resultat -eq 'KO').Count
if ($ko -eq 0) { Write-Host 'RESUME : tout est OK' -ForegroundColor Green }
else { Write-Host "RESUME : $ko test(s) KO" -ForegroundColor Red; exit 1 }
