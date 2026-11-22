@echo off
set PROJ_DIR=%~dp0
cd /d "%PROJ_DIR%"

if not exist bin mkdir bin
if not exist lib mkdir lib

echo [1/3] Verification des dependances...
if not exist "lib\flatlaf.jar" (
    echo Telechargement de FlatLaf...
    curl.exe -L "https://repo1.maven.org/maven2/com/formdev/flatlaf/3.4.1/flatlaf-3.4.1.jar" -o "lib\flatlaf.jar"
)

echo [2/3] Compilation des classes Java...
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib\flatlaf.jar" -d bin @sources.txt
del sources.txt

echo [3/3] Creation de TawkitDesktop.jar...
(
echo Manifest-Version: 1.0
echo Main-Class: com.tawkit.Main
echo Class-Path: lib/flatlaf.jar
echo.
) > manifest.txt
jar cfm TawkitDesktop.jar manifest.txt -C bin com
del manifest.txt

echo Compilation terminee avec succes.
