@echo off
setlocal
for %%I in ("%~dp0..\..\..") do set "GAME=%%~fI"
set "SHEEP=%GAME%\sheep-mod"
if exist "%GAME%\jre\bin\javaw.exe" (
  set "JAVA=%GAME%\jre\bin\javaw.exe"
) else (
  set "JAVA=javaw"
)
if not exist "%SHEEP%\.sheep\bin\sheep-cli.jar" (
  echo [sheep] sheep-cli.jar not found. Reinstall the loader with install.bat.
  pause
  exit /b 2
)
start "" "%JAVA%" -jar "%SHEEP%\.sheep\bin\sheep-cli.jar" gui --game-dir "%GAME%"
