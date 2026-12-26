@echo off
cd /d "%~dp0"
if exist CampusMarket.jar (
  java -jar CampusMarket.jar %*
  exit /b
)
if not exist build mkdir build
javac --release 17 -encoding UTF-8 -d build src\pos\*.java
if errorlevel 1 (pause & exit /b 1)
java -cp build pos.Main %*
if errorlevel 1 pause
