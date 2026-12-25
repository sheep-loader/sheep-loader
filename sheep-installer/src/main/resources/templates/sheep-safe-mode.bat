@echo off
setlocal
for %%I in ("%~dp0..\..\..") do set "GAME=%%~fI"
set "SHEEP=%GAME%\sheep-mod"
set "SHEEP_TARGET="
if exist "%GAME%\game.jar" set "SHEEP_TARGET=%GAME%\game.jar"
if not defined SHEEP_TARGET if exist "%GAME%\aoh3.exe" set "SHEEP_TARGET=%GAME%\aoh3.exe"
if not defined SHEEP_TARGET (
  echo [sheep] Neither game.jar nor aoh3.exe was found in "%GAME%"
  pause
  exit /b 1
)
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
echo [sheep] Safe mode: all mods and mixins are disabled for this launch.
echo [sheep] Logs: "%SHEEP%\.sheep\logs\latest.log"
"%GAME%\jre\bin\java.exe" -Dsheep.safeMode=true -Dsheep.gameDir="%GAME%" -Dsheep.home="%SHEEP%" -Dsheep.debug=true -javaagent:"%SHEEP%\.sheep\loader\sheep-agent.jar" -cp "%SHEEP_TARGET%" aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher %*
set "EXITCODE=%ERRORLEVEL%"
echo [sheep] Game exited with code %EXITCODE%.
pause
exit /b %EXITCODE%
