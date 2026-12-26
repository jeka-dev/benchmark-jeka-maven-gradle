# Minimal builds of the same application

The smallest usual build of TaskBoard (`sample-apps/taskboard`) with each tool, reduced to the same content: the same
dependencies, Java 25, the tests, and an executable Spring Boot JAR.

| Tool   | Files                                                                | Non-blank lines |
|--------|----------------------------------------------------------------------|-----------------|
| JeKa   | [`jeka.properties`](jeka.properties), [`jeka.project.deps`](jeka.project.deps) | 12    |
| Gradle | [`build.gradle`](build.gradle)                                       | 22              |
| Maven  | [`pom.xml`](pom.xml)                                                 | 45              |

The builds measured by the benchmark, in `sample-apps/taskboard`, are longer: they also make the native executable and the
Docker image with Jib.

`./minimal-builds/check.sh` builds the application with the three, checks that they run the same number of tests, and counts
the lines. The `minimal-builds` workflow runs it. Wrapper files are left out of the count for every tool.
