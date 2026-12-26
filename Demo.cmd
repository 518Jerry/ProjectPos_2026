@echo off
cd /d "%~dp0"
if exist CampusMarket.jar (
  java -jar CampusMarket.jar --demo
) else (
  call Run.cmd --demo
)
if errorlevel 1 pause
