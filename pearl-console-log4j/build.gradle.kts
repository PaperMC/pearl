plugins {
  id("pearl.library")
}

description = "Log4j support for pearl: the console appender, pattern converters, a pattern selector, and shutdown."

dependencies {
  api(project(":pearl-console"))
  api(libs.log4jCore)
  // Generates the plugin descriptor that lets Log4j find the plugins by name.
  annotationProcessor(libs.log4jCore)
  compileOnlyApi(libs.jspecify)

  testImplementation(platform(libs.junitBom))
  testImplementation(libs.junitJupiter)
  testRuntimeOnly(libs.junitLauncher)
}

tasks.compileJava {
  // Coordinates for the GraalVM metadata Log4j's annotation processor generates.
  options.compilerArgs.addAll(listOf(
    "-Alog4j.graalvm.groupId=${project.group}",
    "-Alog4j.graalvm.artifactId=${project.name}",
  ))
}

tasks.test {
  useJUnitPlatform()
  systemProperty("net.kyori.ansi.colorLevel", "indexed16")
}
