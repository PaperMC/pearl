plugins {
  id("pearl.base")
  application
}

dependencies {
  implementation(project(":pearl-console-log4j"))
  implementation(libs.adventureMiniMessage)
  implementation(libs.adventureSerializerAnsi)
  implementation(libs.adventureLoggerSlf4j)
  runtimeOnly(libs.log4jSlf4j2)
  runtimeOnly(libs.jlineTerminalFfm)
  // adventure-api's module requires these annotations, but its Gradle metadata leaves them off the runtime classpath.
  runtimeOnly(libs.jetbrainsAnnotations)
  compileOnly(libs.jspecify)
}

application {
  mainModule = "io.papermc.pearl.sandbox"
  mainClass = "io.papermc.pearl.sandbox.PearlSandbox"
  applicationDefaultJvmArgs = listOf("--enable-native-access=org.jline.terminal.ffm")
}

tasks.named<JavaExec>("run") {
  workingDir = rootProject.layout.projectDirectory.dir("run").asFile
  standardInput = System.`in`
  doFirst { workingDir.mkdirs() }
}
