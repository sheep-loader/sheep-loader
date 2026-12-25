@echo off
setlocal
set "HERE=%~dp0"
set "GAME=%~1"
if not "%GAME%"=="" goto have_game
if exist "%HERE%game.jar" set "GAME=%HERE%" & goto have_game
if exist "%HERE%aoh3.exe" set "GAME=%HERE%" & goto have_game
if exist "%CD%\game.jar" set "GAME=%CD%" & goto have_game
if exist "%CD%\aoh3.exe" set "GAME=%CD%" & goto have_game
echo Usage: install.bat "C:\path\to\Age of History 3"
echo Or place this release folder next to Steam game.jar / legacy aoh3.exe and run install.bat.
pause
exit /b 2
:have_game
if "%GAME:~-1%"=="\" set "GAME=%GAME:~0,-1%"
set "JAVA=%GAME%\jre\bin\java.exe"
if not exist "%JAVA%" set "JAVA=java.exe"
"%JAVA%" -jar "%HERE%sheep-installer.jar" install --game-dir "%GAME%" --payload "%HERE%payload"
set "RC=%ERRORLEVEL%"
echo.
if not "%RC%"=="0" echo [sheep] Installation failed with exit code %RC%.
pause
exit /b %RC%
