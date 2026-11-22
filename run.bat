@echo off
chcp 65001 > nul
echo Démarrage de Tawkit Desktop...
cd /d "%~dp0"
java -jar TawkitDesktop.jar
if %ERRORLEVEL% neq 0 (
    echo.
    echo Exécution en mode classes de repli...
    java -cp "bin;lib\flatlaf.jar" com.tawkit.Main
)
