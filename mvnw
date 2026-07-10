#!/bin/sh

# Minimal Maven Wrapper launcher (requires .mvn/wrapper/maven-wrapper.jar).
BASEDIR=$(cd "$(dirname "$0")" && pwd)
WRAPPER_JAR="$BASEDIR/.mvn/wrapper/maven-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "Maven Wrapper jar not found at $WRAPPER_JAR"
  echo "Generate it with: mvn -N -q -DskipTests wrapper:wrapper"
  exit 1
fi

exec java -classpath "$WRAPPER_JAR" -Dmaven.multiModuleProjectDirectory="$BASEDIR" org.apache.maven.wrapper.MavenWrapperMain "$@"
