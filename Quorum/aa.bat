@echo off
setlocal
cd /d "%~dp0"

set "JAVA_EXE=java"
if not "%QUORUM_JAVA%"=="" set "JAVA_EXE=%QUORUM_JAVA%"
if "%QUORUM_JAVA%"=="" if not "%JAVA_HOME%"=="" if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if "%QUORUM_JAVA%"=="" if "%JAVA_HOME%"=="" if exist "C:\Program Files\QuorumStudio\Java\jdk\bin\java.exe" set "JAVA_EXE=C:\Program Files\QuorumStudio\Java\jdk\bin\java.exe"

set "ASM_JAR="
if not "%QUORUM_ASM_JAR%"=="" if exist "%QUORUM_ASM_JAR%" set "ASM_JAR=%QUORUM_ASM_JAR%"
if "%ASM_JAR%"=="" if exist "..\QuorumTomcat\dependencies\libraries\asm-all-5.2.jar" set "ASM_JAR=..\QuorumTomcat\dependencies\libraries\asm-all-5.2.jar"
if "%ASM_JAR%"=="" if exist "C:\Program Files\QuorumStudio\libraries\asm-all-5.2.jar" set "ASM_JAR=C:\Program Files\QuorumStudio\libraries\asm-all-5.2.jar"

set "CP=Run\Quorum.jar;Run\QuorumStandardLibrary.jar;Run\QuorumStandardPlugins.jar;..\QuorumTomcat\dependencies\lib\antlr-3.1.3.jar"
if not "%ASM_JAR%"=="" set "CP=%CP%;%ASM_JAR%"

"%JAVA_EXE%" -cp "%CP%" quorum.Libraries.Language.Compile.Main -accessible-analysis %*
