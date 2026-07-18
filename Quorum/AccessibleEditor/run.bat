@echo off
setlocal
cd /d "%~dp0"
if not exist build\QuorumAccessibleEditor.class call build.bat
if errorlevel 1 exit /b 1

set "JAVA_EXE=java"
if not "%QUORUM_JAVA%"=="" set "JAVA_EXE=%QUORUM_JAVA%"
if "%QUORUM_JAVA%"=="" if not "%JAVA_HOME%"=="" if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if "%QUORUM_JAVA%"=="" if "%JAVA_HOME%"=="" if exist "C:\Program Files\QuorumStudio\Java\jdk\bin\java.exe" set "JAVA_EXE=C:\Program Files\QuorumStudio\Java\jdk\bin\java.exe"

"%JAVA_EXE%" -cp "build;..\Run\QuorumStandardLibrary.jar;..\Run\QuorumStandardPlugins.jar" QuorumAccessibleEditor
