plugins {
  id("me.roundaround.allay")
}

repositories {
  exclusiveContent {
    forRepositories(
      mavenLocal(),
      maven {
        name = "RoundaroundMaven"
        url = uri("https://maven.rnda.dev/releases/")
      }
    )
    filter { includeModuleByRegex("me\\.roundaround", "allay|trove(-.+)?") }
  }
}

dependencies {
  libBundle(platform(libs.trove.bom))
  libBundle(libs.trove.neoforge.core)
  libBundle(libs.trove.config.gui)

  gametestImplementation(platform(libs.trove.bom))
  gametestImplementation(libs.trove.neoforge.gametest)
}
