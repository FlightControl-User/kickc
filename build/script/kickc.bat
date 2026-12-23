@echo off
setlocal
set "KICKC_HOME=%~dp0.."
set "KICKC_JAR="
rem CI replaces the compiler version with the release tag.
for %%I in ("%KICKC_HOME%\jar\KickC-Compiler-*.jar") do (
    if exist "%%~fI" set "KICKC_JAR=%%~fI"
)
if not defined KICKC_JAR (
    echo Missing compiler JAR in "%KICKC_HOME%\jar" 1>&2
    exit /b 1
)
java -jar "%KICKC_JAR%" -I "%KICKC_HOME%\include" -L "%KICKC_HOME%\lib" -F "%KICKC_HOME%\fragment" -P "%KICKC_HOME%\target" %*
exit /b %errorlevel%
