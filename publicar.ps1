# Publica Estampados USB: compila, sube el codigo y crea el release con el APK.
$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
Set-Location $PSScriptRoot

function Fallo($texto) {
    Write-Host ""
    Write-Host "ERROR: $texto" -ForegroundColor Red
    Write-Host "Copia este mensaje y pasaselo a Claude." -ForegroundColor Yellow
    exit 1
}

$repo = 'bayroncorrea/EstampadosUSB'
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'

# 1. Version desde app/build.gradle.kts
$gradle = Get-Content 'app\build.gradle.kts' -Raw
if ($gradle -notmatch 'versionName\s*=\s*"([^"]+)"') { Fallo 'No encontre versionName en app\build.gradle.kts' }
$version = $Matches[1]
$tag = "v$version"
Write-Host "=== Estampados USB $version ===" -ForegroundColor Cyan

# 2. Compilar
Write-Host "`n[1/4] Compilando la app..." -ForegroundColor Cyan
& .\gradlew.bat assembleRelease
if ($LASTEXITCODE -ne 0) { Fallo 'La compilacion fallo (mira las lineas que empiezan con e: arriba).' }
$apk = 'app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $apk)) { Fallo "No se encontro $apk" }

# 3. Subir codigo
Write-Host "`n[2/4] Subiendo el codigo a GitHub..." -ForegroundColor Cyan
if (Test-Path '.github\workflows\compilar-apk.yml') { git rm -q '.github\workflows\compilar-apk.yml' }
git add -A
git diff --cached --quiet
if ($LASTEXITCODE -ne 0) { git commit -q -m "Version $version" }
git push
if ($LASTEXITCODE -ne 0) { Fallo 'git push fallo.' }

# 4. Sesion de GitHub guardada en esta computadora
Write-Host "`n[3/4] Creando la version $tag en GitHub..." -ForegroundColor Cyan
$cred = "protocol=https`nhost=github.com`n`n" | git credential fill
$token = ($cred | Where-Object { $_ -like 'password=*' }) -replace '^password=', ''
if (-not $token) { Fallo 'No encontre la sesion de GitHub guardada.' }
$headers = @{
    Authorization  = "Bearer $token"
    Accept         = 'application/vnd.github+json'
    'User-Agent'   = 'EstampadosUSB'
}

$existe = $null
try { $existe = Invoke-RestMethod "https://api.github.com/repos/$repo/releases/tags/$tag" -Headers $headers } catch { }
if ($existe) { Fallo "Ya existe la version $tag en GitHub. Hay que subir versionName en app\build.gradle.kts." }

$datos = @{
    tag_name    = $tag
    name        = "Estampados USB $version"
    body        = "Version $version"
    make_latest = 'true'
} | ConvertTo-Json
try {
    $release = Invoke-RestMethod "https://api.github.com/repos/$repo/releases" -Method Post -Headers $headers -Body $datos -ContentType 'application/json'
} catch { Fallo "No se pudo crear el release: $($_.Exception.Message)" }

# 5. Adjuntar el APK
Write-Host "`n[4/4] Subiendo el APK..." -ForegroundColor Cyan
$subida = "https://uploads.github.com/repos/$repo/releases/$($release.id)/assets?name=app-release.apk"
try {
    Invoke-RestMethod $subida -Method Post -Headers $headers -InFile $apk -ContentType 'application/vnd.android.package-archive' | Out-Null
} catch { Fallo "No se pudo subir el APK: $($_.Exception.Message)" }

Write-Host ""
Write-Host "LISTO. Version $version publicada." -ForegroundColor Green
Write-Host "Link de descarga:" -ForegroundColor Green
Write-Host "https://github.com/$repo/releases/latest/download/app-release.apk" -ForegroundColor Green
