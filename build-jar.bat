@echo off
REM ============================================================
REM  Build LiemLevel khong can Maven/Gradle - chi can JDK 21+
REM  Dat bien moi truong: set JAVA_HOME=C:\Program Files\Java\jdk-21
REM ============================================================
setlocal enabledelayedexpansion

if "%JAVA_HOME%"=="" (
    echo [LOI] Chua dat JAVA_HOME.
    echo    set JAVA_HOME=C:\Program Files\Java\jdk-21
    exit /b 1
)

set PROJ=%~dp0
set LIBS=%PROJ%libs
set BUILD=%PROJ%build
set OUT=%BUILD%\classes
set JAR=%BUILD%\LiemLevel-1.0.0.jar

if not exist "%LIBS%" (
    echo [LOI] Thieu thu muc libs\ voi cac jar: paper-api, eco, EcoSkills, libreforge, placeholderapi, sqlite-jdbc
    exit /b 1
)

if exist "%BUILD%" rmdir /s /q "%BUILD%"
mkdir "%OUT%"

echo [1/5] Compile...
set CP=
for %%f in ("%LIBS%\*.jar") do set CP=!CP!%%f;
dir /s /b "%PROJ%src\main\java\*.java" > "%BUILD%\sources.txt"
"%JAVA_HOME%\bin\javac.exe" -encoding UTF-8 --release 21 -nowarn -cp "!CP!" -d "%OUT%" @"%BUILD%\sources.txt"
if errorlevel 1 (
    echo [LOI] Compile that bai.
    exit /b 1
)

echo [2/5] Copy resources...
xcopy /e /i /y "%PROJ%src\main\resources" "%OUT%" >nul

echo [3/5] Nhung SQLite driver...
if exist "%LIBS%\sqlite-jdbc.jar" (
    "%JAVA_HOME%\bin\jar.exe" --extract --file "%LIBS%\sqlite-jdbc.jar" -C "%OUT%" org
) else (
    echo    [CANH BAO] Khong thay libs\sqlite-jdbc.jar - jar se thieu driver SQLite.
)

echo [4/5] Dong goi...
"%JAVA_HOME%\bin\jar.exe" --create --file "%JAR%" -C "%OUT%" .
if errorlevel 1 (
    echo [LOI] Dong goi that bai.
    exit /b 1
)

echo [5/5] Xong: %JAR%
echo    Copy file nay vao plugins\ roi khoi dong lai server.
endlocal
