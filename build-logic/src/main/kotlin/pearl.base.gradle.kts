plugins {
  id("net.kyori.indra")
  id("dev.lukebemish.immaculate")
}

indra {
  javaVersions {
    target(25)
  }
}

immaculate {
  workflows.register("java") {
    java()
    palantir {
      // Palantir style; the formatter defaults to Google style.
      args.add("--palantir")
    }
  }
}
