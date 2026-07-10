@echo off
setlocal

set WRAPPER_DIR=%~dp0.mvn\wrapper
set WRAPPER_JAR=%WRAPPER_DIR%\maven-wrapper.jar
set WRAPPER_PROPERTIES=%WRAPPER_DIR%\maven-wrapper.properties

if not exist "%WRAPPER_JAR%" (
  echo Maven Wrapper jar not found at "%WRAPPER_JAR%".
  echo This repository is missing the wrapper JAR.
  echo You can generate it with: mvn -N -q -DskipTests wrapper:wrapper
  exit /b 1
)

set JAVA_EXE=java

"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" -Dmaven.multiModuleProjectDirectory=%~dp0 org.apache.maven.wrapper.MavenWrapperMain %*

endlocal
