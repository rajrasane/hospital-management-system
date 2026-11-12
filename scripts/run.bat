@echo off
setlocal
cd /d "%~dp0.."
if not exist lib\mysql-connector-j-*.jar (
    echo Place MySQL Connector/J in lib first. See README.md.
    exit /b 1
)
call scripts\build.bat
if errorlevel 1 exit /b 1
set "HMS_JAVA=java"
if defined JAVA_HOME set "HMS_JAVA=%JAVA_HOME%\bin\java.exe"
"%HMS_JAVA%" -cp "build/classes;lib/*" hms.Main
