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

allay {
  modrinth {
    dependencies {
      required("fabric-api")
    }
  }

  release {
    loaders.set(listOf("fabric", "quilt"))
  }
}

dependencies {
  libBundle(platform(libs.trove.bom))
  libBundle(libs.trove.fabric.core)
  libBundle(libs.trove.config.gui)

  gametestImplementation(platform(libs.trove.bom))
  gametestImplementation(libs.trove.fabric.gametest)

  testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

configurations {
  testCompileOnly { extendsFrom(configurations.compileOnly.get()) }
  testRuntimeOnly { extendsFrom(configurations.runtimeOnly.get()) }
}

tasks.test {
  useJUnitPlatform()
  workingDir = file("run")
}
