plugins {
  id("pearl.base")
  id("pearl.publishing")
}

dependencies {
  api(platform(project(":pearl-bom")))
}
