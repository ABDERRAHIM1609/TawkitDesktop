$ErrorActionPreference = "Stop"
$ProjDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ProjDir

Write-Host "========================================================" -ForegroundColor Cyan
Write-Host "      Compilation & Empaquetage - Tawkit Desktop" -ForegroundColor Cyan
Write-Host "========================================================" -ForegroundColor Cyan

if (-not (Test-Path "bin")) { New-Item -ItemType Directory -Path "bin" | Out-Null }
if (-not (Test-Path "lib")) { New-Item -ItemType Directory -Path "lib" | Out-Null }

if (-not (Test-Path "lib/flatlaf.jar")) {
    Write-Host "[1/3] Téléchargement de FlatLaf..." -ForegroundColor Yellow
    curl.exe -L "https://repo1.maven.org/maven2/com/formdev/flatlaf/3.4.1/flatlaf-3.4.1.jar" -o "lib/flatlaf.jar"
}

Write-Host "[2/3] Compilation des sources Java..." -ForegroundColor Yellow
$sources = Get-ChildItem -Path "src" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/flatlaf.jar" -d "bin" $sources

Write-Host "[3/3] Génération du JAR exécutable..." -ForegroundColor Yellow
$manifest = @"
Manifest-Version: 1.0
Main-Class: com.tawkit.Main
Class-Path: lib/flatlaf.jar

"@
Set-Content -Path "manifest.txt" -Value $manifest -Encoding ASCII
jar cfm TawkitDesktop.jar manifest.txt -C bin com
Remove-Item "manifest.txt" -Force

Write-Host "========================================================" -ForegroundColor Green
Write-Host "  Succès ! Exécutable généré : TawkitDesktop.jar" -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Green
