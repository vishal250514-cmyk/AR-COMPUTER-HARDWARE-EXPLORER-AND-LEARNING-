@echo off
setlocal
if not exist lib mkdir lib

if not exist "lib\opencv-4.9.0-0.jar" (
    echo Downloading OpenCV 4.9.0 JAR ^(104.5 MB, skipped from GitHub due to 100 MB limit^)...
    curl.exe -L -4 -o "lib\opencv-4.9.0-0.jar" "https://repo1.maven.org/maven2/org/openpnp/opencv/4.9.0-0/opencv-4.9.0-0.jar"
    if %ERRORLEVEL% NEQ 0 (
        echo [ERROR] Failed to download opencv-4.9.0-0.jar
        exit /b 1
    )
)
if not exist "lib\sqlite-jdbc-3.46.1.3.jar" (
    curl.exe -L -4 -o "lib\sqlite-jdbc-3.46.1.3.jar" "https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar"
)
if not exist "lib\slf4j-api-2.0.16.jar" (
    curl.exe -L -4 -o "lib\slf4j-api-2.0.16.jar" "https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.16/slf4j-api-2.0.16.jar"
)
if not exist "lib\slf4j-nop-2.0.16.jar" (
    curl.exe -L -4 -o "lib\slf4j-nop-2.0.16.jar" "https://repo1.maven.org/maven2/org/slf4j/slf4j-nop/2.0.16/slf4j-nop-2.0.16.jar"
)
echo [OK] Dependencies ready in lib\
