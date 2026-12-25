@echo off
setlocal
for %%I in ("%~dp0..\..\..") do set "GAME=%%~fI"
set "SHEEP=%GAME%\sheep-mod"
if exist "%GAME%\jre\bin\java.exe" (
  set "JAVA=%GAME%\jre\bin\java.exe"
) else (
  set "JAVA=java"
)
if not exist "%SHEEP%\.sheep\bin\sheep-cli.jar" (
  echo [sheep] sheep-cli.jar not found. Reinstall the loader with install.bat.
  pause
  exit /b 2
)
"%JAVA%" -jar "%SHEEP%\.sheep\bin\sheep-cli.jar" doctor --game-dir "%GAME%"
echo.
pause
