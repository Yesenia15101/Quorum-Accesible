@echo off
setlocal
cd /d "%~dp0"
if not exist build mkdir build
"C:\Program Files\QuorumStudio\Java\jdk\bin\javac.exe" -encoding UTF-8 -d build -cp "..\Run\QuorumStandardLibrary.jar;..\Run\QuorumStandardPlugins.jar" src\QuorumAccessibleEditor.java
if errorlevel 1 exit /b 1
echo Compilacion correcta.
