plugins {
  `java-test-fixtures`
  id("ru-bizgen.kotlin-convention")
  id("ru-bizgen.testing-convention")
  id("ru-bizgen.dokka-convention")
  id("ru-bizgen.kover-convention")
}

dependencies {
  implementation(kotlin("stdlib"))
  testFixturesImplementation(kotlin("test"))

  testImplementation(kotlin("test"))
  testImplementation(libs.bundles.tests.unit)
  testRuntimeOnly(libs.junit.jupiter.engine)
}

// Эталон для тестов ядра и MCP остаётся доступен после архивации изменения.
tasks.named<ProcessResources>("processTestFixturesResources") {
  from(rootProject.fileTree("sdd/changes") {
    include("**/*align-passport-mrz/specs/passport-mrz/directory.md")
  }.files)
}

// Каждая локаль задаётся при старте отдельной JVM, до загрузки генераторов.
val digitsTestClass = "**/MachineDigitsTest.class"
tasks.test { exclude(digitsTestClass) }

for ((language, country) in listOf("ru" to "RU", "ar" to "EG")) {
  val localeTest = tasks.register<Test>("machineDigits${country}Test") {
    group = "verification"
    description = "Проверка цифровых полей в локали $language-$country"
    enabled = !project.hasProperty("runDistanceFinderTests") && System.getProperty("runDistanceFinderTests") != "true"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    include(digitsTestClass)
    systemProperty("user.language", language)
    systemProperty("user.country", country)
    systemProperty("bizgen.expectedLocale", "$language-$country")
  }
  tasks.check { dependsOn(localeTest) }
}
