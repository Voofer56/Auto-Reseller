@echo off
setlocal
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\test-classes
for /r src\main\java %%f in (*.java) do echo "%%f">> build\main-sources.txt
javac -encoding UTF-8 --release 17 -d build\test-classes @build\main-sources.txt
if errorlevel 1 exit /b 1
xcopy src\main\resources build\test-classes /E /I /Y >nul
javac -encoding UTF-8 --release 17 -cp build\test-classes -d build\test-classes src\test\java\autoreseller\RegressionTestSuite.java
if errorlevel 1 exit /b 1
java -Djava.awt.headless=true -ea -cp build\test-classes autoreseller.RegressionTestSuite %*
endlocal
