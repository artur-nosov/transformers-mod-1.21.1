@echo off
cd /d "%~dp0"
set "JAVA_HOME=%USERPROFILE%\.jdks\temurin-21"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Starting Minecraft 1.21.1 (NeoForge) with Transformers Mod...
call gradlew.bat runClient --no-configuration-cache
pause
