@echo off
setlocal
cd /d "%~dp0.."
call scripts\build.bat
if errorlevel 1 exit /b 1
set "HMS_JAVAC=javac"
set "HMS_JAVA=java"
if defined JAVA_HOME set "HMS_JAVAC=%JAVA_HOME%\bin\javac.exe"
if defined JAVA_HOME set "HMS_JAVA=%JAVA_HOME%\bin\java.exe"
if not exist build\test-classes mkdir build\test-classes
(for /r tests %%f in (*.java) do @echo "%%f") > build\test-sources.txt
"%HMS_JAVAC%" --release 17 -Xlint:all,-serial -encoding UTF-8 -cp build/classes -d build/test-classes @build/test-sources.txt
if errorlevel 1 exit /b 1
"%HMS_JAVA%" -Dhms.config=config/test-database.properties -cp "build/classes;build/test-classes;lib/*" hms.IntegrationTest
if errorlevel 1 exit /b 1
if "%~1"=="--gui" "%HMS_JAVA%" -Dhms.config=config/test-database.properties -cp "build/classes;build/test-classes;lib/*" hms.GuiSmokeTest
