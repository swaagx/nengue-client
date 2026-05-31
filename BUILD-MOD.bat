@echo off
setlocal
cd /d "%~dp0mod_189"

set "JAVA_HOME=C:\Program Files\Java\jdk-1.8"
if not exist "%JAVA_HOME%\bin\java.exe" (
    set "JAVA_HOME="
)
set "JAR=build\libs\NovaOverlay-1.8.9-1.0.jar"
set "FORGE_MODS=%APPDATA%\.minecraft\mods"
set "LUNAR_MODS=%USERPROFILE%\.lunarclient\profiles\lunar\1.8\mods\forge-1.8.9"

echo Compilando (offline, usa cache local)...
call gradlew.bat build --offline --no-daemon
if errorlevel 1 (
    echo.
    echo Offline falhou - tentando com internet...
    call gradlew.bat build --no-daemon
    if errorlevel 1 (
        echo.
        echo Build falhou.
        echo Se aparecer UnknownHostException, verifique internet/DNS/VPN/proxy.
        pause
        exit /b 1
    )
)

if not exist "%JAR%" (
    echo.
    echo ERRO: JAR nao encontrado em %JAR%
    pause
    exit /b 1
)

if not exist "%FORGE_MODS%" mkdir "%FORGE_MODS%"
if not exist "%LUNAR_MODS%" mkdir "%LUNAR_MODS%"

copy /Y "%JAR%" "%FORGE_MODS%\" >nul
copy /Y "%JAR%" "%LUNAR_MODS%\" >nul

echo.
echo OK - NovaOverlay copiado para:
echo   Forge:  %FORGE_MODS%\NovaOverlay-1.8.9-1.0.jar
echo   Lunar:  %LUNAR_MODS%\NovaOverlay-1.8.9-1.0.jar
echo.
echo Lunar: ative o modulo Forge e marque NovaOverlay como Enabled.
echo Menu in-game: INSERT ou F8
pause
