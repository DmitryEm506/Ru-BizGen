plugins {
  id("ru-bizgen.kotlin-convention")
  id("ru-bizgen.testing-convention")
  id("ru-bizgen.dokka-convention")
  alias(libs.plugins.jmh)
  alias(libs.plugins.kotlin.allopen)
  alias(libs.plugins.kotlin.serialization)
}

dependencies {
  implementation(project(":ru-bizgen-core"))
  implementation(libs.kotlinx.serialization.json)

  jmhImplementation(libs.jmh.core)
  jmhAnnotationProcessor(libs.jmh.proc)

  testImplementation(libs.junit.jupiter.api)
  testRuntimeOnly(libs.junit.jupiter.engine)
  testRuntimeOnly(libs.junit.platform.launcher)
}

val jmhApiByConf = configurations.create("jmhApiByConf") {
  isCanBeResolved = false
  isCanBeConsumed = true
  extendsFrom(configurations.jmhRuntimeClasspath.get())
}

artifacts {
  add(jmhApiByConf.name, tasks.named("jmhJar"))
}

allOpen {
  annotation("org.openjdk.jmh.annotations.State")
}

val reportDir = layout.buildDirectory.dir("reports/jmh")
val jmhJson = reportDir.map { it.file("jmh-result.json") }

jmh {
  includeTests = false
  includes = listOf("ru.eda.plgn.bizgen.perf.bench.*Benchmark.*")
  resultFormat = "JSON"
  resultsFile = jmhJson
  duplicateClassesStrategy = DuplicatesStrategy.WARN
  profilers = listOf("gc", "stack")
}

dokka {
  dokkaSourceSets.getByName("main") {
    sourceRoots.from(sourceSets.jmh.get().kotlin.srcDirs)

    sourceLink {
      localDirectory.set(file("src/jmh/kotlin"))
      remoteUrl("https://github.com/DmitryEm506/Ru-BizGen/blob/dev/${project.name}/src/jmh/kotlin")
      remoteLineSuffix.set("#L")
    }
  }
}

tasks {
  register<JavaExec>("jmhMarkdownReport") {
    group = "benchmark"
    description = "Формирует полный отчёт JMH или выборку из указанного JSON"

    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("ru.eda.plgn.bizgen.perf.jmh.report.JmhMarkdownReportKt")

    val sample = providers.gradleProperty("jmhSample").orNull
    val directory = reportDir.get().asFile
    if (sample == null) {
      dependsOn("jmh")
      args(jmhJson.get().asFile, directory.resolve("jmh-report.md"))
    } else {
      args(rootProject.file(sample), directory.resolve("jmh-sample.md"), "--sample")
    }
  }
}
