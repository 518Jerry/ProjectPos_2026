@echo off
cd /d "%~dp0"
if not exist build mkdir build
javac --release 17 -encoding UTF-8 -d build src\pos\*.java test\pos\*.java || exit /b 1
java -cp build pos.Checks || exit /b 1
java -Djava.awt.headless=true -cp build pos.Walkthrough || exit /b 1
if "%1"=="" pause
