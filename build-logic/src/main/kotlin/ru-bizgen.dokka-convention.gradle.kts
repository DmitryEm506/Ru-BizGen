import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier

plugins {
  id("org.jetbrains.dokka")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
val dokkaRevision = providers.gradleProperty("dokkaRevision").orNull

dokka {
  moduleName.set(project.name)
  moduleVersion.set(version.toString())

  dokkaSourceSets.getByName("main") {
    jdkVersion.set(libs.findVersion("java").get().requiredVersion.toInt())
    languageVersion.set(libs.findVersion("kotlin").get().requiredVersion)
    reportUndocumented.set(true)

    documentedVisibilities(VisibilityModifier.Public, VisibilityModifier.Protected)

    // Общий корень сохраняет и main/kotlin, и jmh/kotlin в адресе исходника.
    dokkaRevision?.let { revision ->
      require(revision.matches(Regex("[0-9a-f]{40}"))) { "Для dokkaRevision нужен полный SHA коммита" }
      sourceLink {
        localDirectory.set(file("src"))
        remoteUrl("https://github.com/DmitryEm506/Ru-BizGen/blob/$revision/${project.name}/src")
        remoteLineSuffix.set("#L")
      }
    }
  }

  dokkaPublications.getByName("html") {
    suppressInheritedMembers.set(true)
    offlineMode.set(true)
  }

  // HTML-кастомизация должна быть и на модулях: иначе header/CSS есть только на корневой странице.
  // https://github.com/Kotlin/dokka/issues/3883
  pluginsConfiguration.html {
    templatesDir.set(rootProject.file(".config/dokka/templates"))
    customStyleSheets.from(rootProject.file(".config/dokka/archunit-nav.css"))
  }
}
