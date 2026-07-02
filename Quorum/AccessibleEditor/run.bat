@echo off
setlocal
cd /d "%~dp0"
if not exist build\QuorumAccessibleEditor.class call build.bat
if errorlevel 1 exit /b 1
"C:\Program Files\QuorumStudio\Java\jdk\bin\java.exe" -cp "build;..\Run\QuorumStandardLibrary.jar;..\Run\QuorumStandardPlugins.jar" QuorumAccessibleEditor
