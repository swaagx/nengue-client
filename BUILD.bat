@echo off

setlocal enabledelayedexpansion

title NENGUE CLIENT - Build

echo Compilando...



set "ROOT=%~dp0"

set "RELEASE=%ROOT%release"

set "BUILD=%ROOT%nengue-agent\build"

set "AH=%ROOT%attach-helper"

set "ASM=%ROOT%nengue-agent\lib\asm-9.7.jar"

set "JNA=%ROOT%nengue-agent\lib\jna-5.14.0.jar"

set "STUBS=%ROOT%nengue-agent\stubs"

set "TOOLS=C:\Program Files\Java\jdk-1.8\lib\tools.jar"

set "JAVAC=C:\Program Files\Java\jdk-1.8\bin\javac.exe"

set "JAR=C:\Program Files\Java\jdk-1.8\bin\jar.exe"

set "CSC=%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe"



if not exist "%RELEASE%" mkdir "%RELEASE%"

if exist "%BUILD%" rmdir /s /q "%BUILD%"
mkdir "%BUILD%"



if not exist "%ASM%" curl.exe -L -o "%ASM%" "https://repo1.maven.org/maven2/org/ow2/asm/asm/9.7/asm-9.7.jar"

if not exist "%JNA%" curl.exe -L -o "%JNA%" "https://repo1.maven.org/maven2/net/java/dev/jna/jna/5.14.0/jna-5.14.0.jar"



set "JAVAFILES="

for /r "%ROOT%nengue-agent\src" %%F in (*.java) do set "JAVAFILES=!JAVAFILES! "%%F""

"%JAVAC%" -source 8 -target 8 -cp "%JNA%;%ASM%;%STUBS%" -d "%BUILD%" !JAVAFILES!

if errorlevel 1 exit /b 1



pushd "%BUILD%"

"%JAR%" xf "%JNA%"

"%JAR%" xf "%ASM%"

if exist "%BUILD%\net" rmdir /s /q "%BUILD%\net"
"%JAR%" cvfm "%RELEASE%\nengue-agent.jar" "%ROOT%nengue-agent\MANIFEST.MF" com org META-INF >nul

popd



"%JAVAC%" -source 8 -target 8 -cp "%TOOLS%" -d "%AH%" "%AH%\AttachMain.java"

if errorlevel 1 exit /b 1

"%JAR%" cvfm "%RELEASE%\attach-helper.jar" "%AH%\MANIFEST.MF" -C "%AH%" AttachMain.class >nul



if not exist "%RELEASE%\jattach.exe" (

    curl.exe -L -o "%TEMP%\jattach-windows.zip" "https://github.com/jattach/jattach/releases/download/v2.2/jattach-windows.zip"

    powershell -Command "Expand-Archive -Path '%TEMP%\jattach-windows.zip' -DestinationPath '%TEMP%\jattach-win' -Force"

    for /r "%TEMP%\jattach-win" %%F in (*.exe) do copy /Y "%%F" "%RELEASE%\jattach.exe" >nul

)



"%CSC%" /nologo /target:winexe /out:"%RELEASE%\NengueClient.exe" ^

  /resource:"%RELEASE%\nengue-agent.jar",nengue_agent.jar ^

  /resource:"%RELEASE%\attach-helper.jar",attach_helper.jar ^

  /resource:"%RELEASE%\jattach.exe",jattach.exe ^

  /reference:System.dll /reference:System.Windows.Forms.dll /reference:System.Drawing.dll ^

  "%ROOT%launcher\NengueClient.cs" "%ROOT%launcher\ControlPanel.cs"



echo OK: release\NengueClient.exe

pause

