@echo off
setlocal
cd /d "%~dp0.."
set "HMS_JAVAC=javac"
if defined JAVA_HOME set "HMS_JAVAC=%JAVA_HOME%\bin\javac.exe"
if not exist build\classes mkdir build\classes
(for /r src %%f in (*.java) do @echo "%%f") > build\sources.txt
"%HMS_JAVAC%" --release 17 -Xlint:all,-serial -encoding UTF-8 -d build\classes @build\sources.txt
if errorlevel 1 exit /b 1
echo Build successful.
