@echo off
setlocal
for %%I in ("%~dp0..\..\..") do set "GAME=%%~fI"
set "SHEEP=%GAME%\sheep-mod"
cd /d "%GAME%"
if not exist "%GAME%\jre\bin\java.exe" (
  echo [sheep] Bundled JRE not found: "%GAME%\jre\bin\java.exe"
  pause
  exit /b 1
)
if not exist "%SHEEP%\.sheep\loader\sheep-agent.jar" (
  echo [sheep] Loader is not installed. Run install.bat first.
  pause
  exit /b 1
)
echo [sheep] Debug launch. Logs: "%SHEEP%\.sheep\logs\latest.log"
set "SHEEP_EXTRA="
if /I "%SHEEP_SAFE_MODE%"=="1" set "SHEEP_EXTRA=%SHEEP_EXTRA% -Dsheep.safeMode=true"
if /I "%SHEEP_SAFE_MODE%"=="true" set "SHEEP_EXTRA=%SHEEP_EXTRA% -Dsheep.safeMode=true"
if not "%SHEEP_DISABLE_MODS%"=="" set "SHEEP_EXTRA=%SHEEP_EXTRA% -Dsheep.disableMods=%SHEEP_DISABLE_MODS%"
"%GAME%\jre\bin\java.exe" %SHEEP_EXTRA% -Dsheep.gameDir="%GAME%" -Dsheep.home="%SHEEP%" -Dsheep.debug=true -javaagent:"%SHEEP%\.sheep\loader\sheep-agent.jar" -cp "%GAME%\aoh3.exe" aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher %*
set "EXITCODE=%ERRORLEVEL%"
echo [sheep] Game exited with code %EXITCODE%.
pause
exit /b %EXITCODE%
