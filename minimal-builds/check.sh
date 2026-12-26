#!/usr/bin/env bash
# Builds TaskBoard with each minimal build, in a copy of the application. Needs a JDK 25 in JAVA_HOME.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
app="$here/../sample-apps/taskboard"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

lines() { cat "$@" | grep -cv '^[[:space:]]*$'; }
expect() { if [ "$2" != "$3" ]; then echo "ERROR: $1: $2, expected $3" >&2; exit 1; fi; echo "$1: $2"; }
# Number of tests in the JUnit XML reports under a folder
tests() {
  find "$1" -name 'TEST-*.xml' -exec grep -ho '<testsuite [^>]*' {} + | grep -o ' tests="[0-9]*"' | tr -dc '0-9\n' |
    awk '{s += $1} END {print s + 0}'
}
prepare() {
  mkdir -p "$work/$1"
  cp -R "$app" "$work/$1/taskboard"
  cd "$work/$1/taskboard"
  rm -rf pom.xml build.gradle build.mill jeka.properties jeka.project.deps target build jeka-output .jeka-work .gradle out
  shift
  for f in "$@"; do cp "$here/$f" .; done
}

expect "JeKa lines" "$(lines "$here/jeka.properties" "$here/jeka.project.deps")" 12
expect "Gradle lines" "$(lines "$here/build.gradle")" 22
expect "Maven lines" "$(lines "$here/pom.xml")" 45

prepare maven pom.xml
./mvnw -B -ntp package
maven_tests="$(tests target/surefire-reports)"
maven_jar="$PWD/target/taskboard-0.0.1-SNAPSHOT.jar"

prepare gradle build.gradle
./gradlew --no-daemon build
gradle_tests="$(tests build/test-results/test)"
gradle_jar="$PWD/build/libs/taskboard.jar"

prepare jeka jeka.properties jeka.project.deps
JEKA_JDK_HOME="$JAVA_HOME" ./jeka project: build
jeka_tests="$(tests jeka-output)"
jeka_jar="$PWD/jeka-output/taskboard.jar"

[ "$maven_tests" -gt 0 ] || { echo "ERROR: no test found" >&2; exit 1; }
echo "Maven tests: $maven_tests"
expect "Gradle tests" "$gradle_tests" "$maven_tests"
expect "JeKa tests" "$jeka_tests" "$maven_tests"

# Each JAR starts and answers
cd "$here/.."
for jar in "$maven_jar" "$gradle_jar" "$jeka_jar"; do ./jeka bench: kind=jar target="$jar" smoke; done
