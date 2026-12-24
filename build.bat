@echo off
rem Builds the mod from any folder. Needs a JDK 17 or newer; Gradle downloads everything else.
setlocal
cd /d "%~dp0"

rem Remove jars of earlier builds, their names change with the Git version.
if exist "build\libs\*.jar" del /q "build\libs\*.jar"

call gradlew.bat build
if errorlevel 1 goto :failed

echo.
echo ============================================================
echo  BUILD OK - copy this file into the "mods" folder:
echo ============================================================
for %%f in ("build\libs\*.jar") do (
  echo %%~nf| findstr /i /e /c:"-dev" /c:"-sources" /c:"-javadoc" /c:"-api" >nul
  if errorlevel 1 echo  %%~ff
)
echo.
pause
exit /b 0

:failed
echo.
echo ============================================================
echo  BUILD FAILED - see the messages above.
echo  If Java was not found: install a JDK 17 or newer.
echo ============================================================
echo.
pause
exit /b 1
