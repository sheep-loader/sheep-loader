@echo off
setlocal
set "HERE=%~dp0"
set "GAME=%~1"
set "PURGE=%~2"
if not "%GAME%"=="" goto have_game
if exist "%HERE%game.jar" set "GAME=%HERE%" & goto have_game
if exist "%HERE%aoh3.exe" set "GAME=%HERE%" & goto have_game
if exist "%CD%\game.jar" set "GAME=%CD%" & goto have_game
if exist "%CD%\aoh3.exe" set "GAME=%CD%" & goto have_game
echo Usage: uninstall.bat "C:\path\to\Age of History 3" [--purge]
echo Without --purge only sheep-mod\.sheep is removed; your mods are kept.
pause
exit /b 2
:have_game
if "%GAME:~-1%"=="\" set "GAME=%GAME:~0,-1%"
set "JAVA=%GAME%\jre\bin\java.exe"
if not exist "%JAVA%" set "JAVA=java.exe"
"%JAVA%" -jar "%HERE%sheep-installer.jar" uninstall --game-dir "%GAME%" %PURGE%
set "RC=%ERRORLEVEL%"
echo.
pause
exit /b %RC%
