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
echo [sheep] Safe mode: all mods and mixins are disabled for this launch.
echo [sheep] Logs: "%SHEEP%\.sheep\logs\latest.log"
"%GAME%\jre\bin\java.exe" -Dsheep.safeMode=true -Dsheep.gameDir="%GAME%" -Dsheep.home="%SHEEP%" -Dsheep.debug=true -javaagent:"%SHEEP%\.sheep\loader\sheep-agent.jar" -cp "%GAME%\aoh3.exe" aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher %*
set "EXITCODE=%ERRORLEVEL%"
echo [sheep] Game exited with code %EXITCODE%.
pause
exit /b %EXITCODE%
