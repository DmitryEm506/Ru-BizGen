package ru.eda.plgn.bizgen.perf.jmh.report.service

import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider
import ru.eda.plgn.bizgen.perf.jmh.report.data.Benchmark
import ru.eda.plgn.bizgen.perf.jmh.report.data.Environment
import ru.eda.plgn.bizgen.perf.jmh.report.data.Fork
import ru.eda.plgn.bizgen.perf.jmh.report.data.JmhSourceReportMetric
import ru.eda.plgn.bizgen.perf.jmh.report.data.JmhSourceReportResult
import ru.eda.plgn.bizgen.perf.jmh.report.data.Measurement
import ru.eda.plgn.bizgen.perf.jmh.report.data.ResultReportData
import ru.eda.plgn.bizgen.perf.jmh.report.data.Warmup

/**
 * Преобразование исходного JMH отчета в удобную структуру.
 *
 * @author Dmitry_Emelyanenko
 */
object ReportConverter {

  private val generators = GeneratorInfoProvider.generatorInfos.associateBy {
    "ru.eda.plgn.bizgen.perf.bench.impl.${it.generator.javaClass.simpleName}Benchmark.generate"
  }

  /** Проверяет состав прогона. Только явная выборка [sample] допускает пропуск генераторов. */
  fun toResultReport(source: List<JmhSourceReportResult>, sample: Boolean = false): ResultReportData {
    val rows = source.filter { it.mode == "avgt" && it.primaryMetric.valueIn("us/op") != null }
    require(rows.isNotEmpty()) { "Нет пригодных замеров среднего времени (avgt, us/op)" }

    val byName = rows.groupBy { it.benchmark }
    val missing = if (sample) emptySet() else generators.keys - byName.keys
    val unknown = byName.keys - generators.keys
    val duplicates = byName.filterValues { it.size > 1 }.keys
    require(missing.isEmpty() && unknown.isEmpty() && duplicates.isEmpty()) {
      "Неверный состав JMH. Пропущены $missing, неизвестны $unknown, повторяются $duplicates"
    }

    val benchmarks = generators.mapNotNull { (method, info) ->
      val row = byName[method]?.single() ?: return@mapNotNull null
      Benchmark(
        name = info.generator.javaClass.simpleName,
        title = info.name,
        avgTimeUs = requireNotNull(row.primaryMetric.score),
        allocBytes = row.secondaryMetrics?.get("gc.alloc.rate.norm")?.valueIn("B/op")
          ?: row.secondaryMetrics?.get("·gc.alloc.rate.norm")?.valueIn("B/op"),
      )
    }
    return ResultReportData(extractEnvironment(rows.first()), benchmarks, generators.size, sample)
  }

  private fun JmhSourceReportMetric.valueIn(unit: String): Double? =
    score?.takeIf { scoreUnit == unit && it.isFinite() && it >= 0 }

  private fun extractEnvironment(row: JmhSourceReportResult): Environment = with(row) {
    Environment(
      vmNameAndVersion = "$vmName ($vmVersion)",
      jdkVersion = jdkVersion,
      jmhVersion = jmhVersion,
      fork = Fork(value = forks, args = jvmArgs.filterNot { it.startsWith("-D") }),
      warmup = Warmup(iterations = warmupIterations, time = warmupTime),
      measurement = Measurement(iterations = measurementIterations, time = measurementTime),
    )
  }
}
