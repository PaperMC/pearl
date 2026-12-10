plugins {
  id("pearl.library")
}

description = "An interactive console for Java servers and other long-running programs."

dependencies {
  api(libs.jlineReader)
  api(libs.slf4jApi)
  api(libs.ansi)
  compileOnlyApi(libs.jspecify)
}
