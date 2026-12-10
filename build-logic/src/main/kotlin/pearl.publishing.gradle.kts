plugins {
  id("net.kyori.indra.publishing")
}

indra {
  publishSnapshotsTo("paperSnapshots", "https://repo.papermc.io/repository/maven-snapshots/")
  publishReleasesTo("paperReleases", "https://repo.papermc.io/repository/maven-releases/")
  mitLicense()
  github("PaperMC", "pearl")
  signWithKeyFromProperties("signingKey", "signingPassword")
}
