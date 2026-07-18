@echo off
setlocal
cd /d "%~dp0"
if not exist build mkdir build

set "JAVAC_EXE=javac"
if not "%QUORUM_JAVAC%"=="" set "JAVAC_EXE=%QUORUM_JAVAC%"
if "%QUORUM_JAVAC%"=="" if not "%JAVA_HOME%"=="" if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
if "%QUORUM_JAVAC%"=="" if "%JAVA_HOME%"=="" if exist "C:\Program Files\QuorumStudio\Java\jdk\bin\javac.exe" set "JAVAC_EXE=C:\Program Files\QuorumStudio\Java\jdk\bin\javac.exe"

"%JAVAC_EXE%" -encoding UTF-8 -d build -cp "..\Run\QuorumStandardLibrary.jar;..\Run\QuorumStandardPlugins.jar" src\QuorumAccessibleEditor.java
if errorlevel 1 exit /b 1
echo Compilacion correcta.
