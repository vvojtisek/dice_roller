pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "Dice Roller"

include(":app")

// Patch transitive build/plugin/test dependencies that Dependabot cannot bump directly
// because they are pulled in by AGP, KSP, Lint, or Gradle plugins.
fun isVersionBelow(version: String?, minVersion: String): Boolean {
  if (version.isNullOrBlank()) return false
  val cur = version.substringBefore("-").split(".").mapNotNull { it.toIntOrNull() }
  val min = minVersion.substringBefore("-").split(".").mapNotNull { it.toIntOrNull() }
  val len = maxOf(cur.size, min.size)
  for (i in 0 until len) {
    val c = cur.getOrElse(i) { 0 }
    val m = min.getOrElse(i) { 0 }
    if (c != m) return c < m
  }
  return false
}

fun org.gradle.api.artifacts.Configuration.patchVulnerableTransitives() {
  resolutionStrategy.eachDependency {
    when ("${requested.group}:${requested.name}") {
      "com.google.guava:guava" ->
        if (isVersionBelow(requested.version, "33.7.2")) {
          val flavor = if (requested.version?.endsWith("-android") == true) "-android" else "-jre"
          useVersion("33.7.2$flavor")
          because("Fix CVE-2026-102554 (GHSA-xxph-c9ww-hj94)")
        }
      "org.bouncycastle:bcprov-jdk18on",
      "org.bouncycastle:bcpkix-jdk18on",
      "org.bouncycastle:bcutil-jdk18on" ->
        if (isVersionBelow(requested.version, "1.86")) {
          useVersion("1.86")
          because("Fix CVE-2026-8763, CVE-2026-13506, and CVE-2026-5588")
        }
      "org.bitbucket.b_c:jose4j" ->
        if (isVersionBelow(requested.version, "0.9.6")) {
          useVersion("0.9.6")
          because("Fix CVE-2024-29371 (GHSA-3677-xxcr-wjqv)")
        }
      "org.jdom:jdom2" ->
        if (isVersionBelow(requested.version, "2.0.6.1")) {
          useVersion("2.0.6.1")
          because("Fix CVE-2021-33813 (GHSA-2363-cqg2-863c)")
        }
      "org.apache.commons:commons-lang3" ->
        if (isVersionBelow(requested.version, "3.18.0")) {
          useVersion("3.18.0")
          because("Fix CVE-2025-48924 (GHSA-j288-q9x7-2f5v)")
        }
      "org.apache.httpcomponents:httpclient" ->
        if (isVersionBelow(requested.version, "4.5.14")) {
          useVersion("4.5.14")
          because("Fix CVE-2020-13956 (GHSA-7r82-7xv7-xcpj)")
        }
    }
  }
}

gradle.beforeProject {
  buildscript.configurations.configureEach { patchVulnerableTransitives() }
  configurations.configureEach { patchVulnerableTransitives() }
}
