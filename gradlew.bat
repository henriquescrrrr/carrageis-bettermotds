@rem Gradle Wrapper bootstrap (Windows)
@rem Ensures gradle\wrapper\gradle-wrapper.jar is present, then runs the wrapper.

@echo off
setlocal

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.

set WRAPPER_DIR=%DIRNAME%gradle\wrapper
set WRAPPER_JAR=%WRAPPER_DIR%\gradle-wrapper.jar

if not exist "%WRAPPER_DIR%" (
  mkdir "%WRAPPER_DIR%" >NUL 2>&1
)

if not exist "%WRAPPER_JAR%" (
  echo gradle-wrapper.jar not found. Downloading from Maven Central...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $u='https://repo1.maven.org/maven2/org/gradle/gradle-wrapper/8.8/gradle-wrapper-8.8.jar'; Invoke-WebRequest -UseBasicParsing -Uri $u -OutFile '%WRAPPER_JAR%'; exit 0 } catch { Write-Host $_; exit 1 }"
  if errorlevel 1 (
    echo Failed to download gradle-wrapper.jar
    exit /b 1
  )
)

set JAVA_EXE=java

"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*

endlocal
