plugins {
  `java-platform`
  id("pearl.publishing")
}

indra {
  configurePublications {
    from(components["javaPlatform"])
  }
}
