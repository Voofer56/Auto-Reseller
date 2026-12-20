@echo off
setlocal
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes
for /r src\main\java %%f in (*.java) do echo "%%f">> build\sources.txt
javac -encoding UTF-8 --release 17 -d build\classes @build\sources.txt
if errorlevel 1 exit /b 1
xcopy src\main\resources build\classes /E /I /Y >nul
jar --create --file build\AutoReseller.jar --main-class autoreseller.Main -C build\classes .
if errorlevel 1 exit /b 1
echo Build complete: build\AutoReseller.jar
endlocal
