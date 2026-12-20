package ru.eda.plgn.bizgen.perf.jmh.report

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider
import ru.eda.plgn.bizgen.perf.jmh.report.service.JmhReportExtractor
import ru.eda.plgn.bizgen.perf.jmh.report.service.ReportConverter
import ru.eda.plgn.bizgen.perf.jmh.report.service.ReportMdConfigurer
import java.io.File

/** Проверки преобразования JSON JMH в отчёт по генераторам. */
internal class JmhMarkdownReportTest {

  @Test
  fun `обе версии JMH сохраняют время и переводят байты в КиБ`() {
    for ((version, key) in listOf("1.36" to "·gc.alloc.rate.norm", "1.37" to "gc.alloc.rate.norm")) {
      val report = sample(result(version = version, key = key))
      assertTrue("JMH $version" in report)
      assertTrue("| 2.125000 | 1.500 |" in report, report)
    }
  }

  @Test
  fun `без аллокаций время сохраняется а ноль отличается от пропуска`() {
    for (score in listOf(null, "\"NaN\"", "null", "\"Infinity\"")) {
      assertTrue("| 2.125000 | нет данных |" in sample(result(memory = score)))
    }
    assertTrue("| 2.125000 | 0.000 |" in sample(result(memory = "0")))
  }

  @Test
  fun `без пригодного времени нельзя сформировать даже выборку`() {
    for (json in listOf("", result(mode = "thrpt"), result(time = "null"), result(time = "\"NaN\""),
      result(time = "\"Infinity\""), result(time = "-1"), result().replace("us/op", "ms/op"))) {
      assertThrows(IllegalArgumentException::class.java) { sample(json) }
    }
  }

  private val names = GeneratorInfoProvider.generatorInfos.map { it.generator.javaClass.simpleName }

  @Test
  fun `полный отчёт выводит каждый генератор в порядке реестра`() {
    val report = render(names.reversed().joinToString { result(name = it) })
    val actual = report.lines().filter { " - _" in it }.map { it.removePrefix("| ").substringBefore(" - _") }
    assertEquals(names, actual)
  }

  @Test
  fun `проверка состава выявляет пропуск повтор и замену при совпадающем числе строк`() {
    val missing = names.first()
    val remaining = names.drop(1)
    for (replacement in listOf(remaining.first(), "UnknownGenerator")) {
      val input = (remaining + replacement).joinToString { result(name = it) }
      val error = assertThrows(IllegalArgumentException::class.java) { render(input) }
      assertTrue(missing in error.message.orEmpty())
      assertTrue(replacement in error.message.orEmpty())
    }
    assertThrows(IllegalArgumentException::class.java) { render(result()) }
  }

  @Test
  fun `выборка показывает охват и окружение пригодного замера`() {
    val report = sample(result(mode = "thrpt", version = "1.36") + "," + result())
    assertTrue("1 из ${names.size}" in report)
    assertTrue("UuidAsStrGenerator" in report)
    assertTrue("JMH 1.37" in report)
    assertTrue("мгновенный отклик" !in report)
  }

  @Test
  fun `запись по указанному пути происходит только после проверки`(@TempDir dir: File) {
    val input = dir.resolve("замеры JMH.json")
    val output = dir.resolve("вложенный каталог/jmh-report.md")
    val args = arrayOf(input.path, output.path)
    input.writeText("[]")
    assertThrows(IllegalArgumentException::class.java) { main(args) }
    assertTrue(!output.exists())

    input.writeText(names.joinToString(prefix = "[", postfix = "]") { result(name = it) })
    main(args)
    val text = output.readText()
    assertTrue("JMH 1.37" in text)
    assertTrue("Полный отчёт" in text)
    assertEquals(names.size, text.lines().count { " - _" in it })

    input.writeText("[${result()}]")
    val sample = dir.resolve("jmh-sample.md")
    main(arrayOf(input.path, sample.path, "--sample"))
    assertTrue("1 из ${names.size}" in sample.readText())
    assertEquals(text, output.readText())
  }

  private fun sample(json: String): String = render(json, sample = true)

  private fun render(json: String, sample: Boolean = false): String {
    val rows = JmhReportExtractor.parse("[$json]")
    return ReportMdConfigurer.configureMd(ReportConverter.toResultReport(rows, sample))
  }

  private fun result(
    version: String = "1.37",
    key: String = "gc.alloc.rate.norm",
    memory: String? = "1536",
    name: String = "UuidAsStrGenerator",
    mode: String = "avgt",
    time: String = "2.125",
  ): String {
    val metrics = memory?.let { """, "secondaryMetrics": {"$key": {"score": $it, "scoreUnit": "B/op"}}""" }.orEmpty()
    return """
      {
        "benchmark": "ru.eda.plgn.bizgen.perf.bench.impl.${name}Benchmark.generate",
        "mode": "$mode", "jmhVersion": "$version", "jdkVersion": "21", "forks": 1,
        "warmupIterations": 0, "warmupTime": "1 s", "measurementIterations": 1, "measurementTime": "200 ms",
        "jvmArgs": [], "vmName": "OpenJDK", "vmVersion": "21", "threads": 1,
        "primaryMetric": {"score": $time, "scoreUnit": "us/op"}$metrics
      }
    """.trimIndent()
  }
}
