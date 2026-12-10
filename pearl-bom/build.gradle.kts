plugins {
  id("pearl.bom")
}

description = "A bill of materials that aligns the versions of pearl's modules."

dependencies {
  constraints {
    // Every published module; the sandbox isn't published.
    for (subproject in rootProject.subprojects) {
      if (subproject != project && subproject.name != "pearl-sandbox") {
        api(project(subproject.path))
      }
    }
  }
}
