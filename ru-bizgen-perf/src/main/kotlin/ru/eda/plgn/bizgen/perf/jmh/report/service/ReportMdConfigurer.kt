package ru.eda.plgn.bizgen.perf.jmh.report.service

import ru.eda.plgn.bizgen.perf.jmh.report.data.ResultReportData
import java.util.Locale

/** Формирование отчёта о производительности генераторов. */
object ReportMdConfigurer {

  /** Выводит параметры прогона и результаты в порядке реестра. */
  fun configureMd(data: ResultReportData): String = buildString {
    val env = data.environment
    val scope = if (data.sample) "Выборочный отчёт" else "Полный отчёт"
    appendLine("# Производительность генераторов")
    appendLine()
    appendLine("$scope. Охват генераторов — ${data.benchmarks.size} из ${data.totalGenerators}.")
    appendLine("JMH измеряет вызов `generate().toEditor`. Время работы интерфейса IDE в замер не входит.")
    appendLine()
    appendLine("## Параметры прогона")
    appendLine()
    appendLine("- JMH ${env.jmhVersion}, режим `AverageTime`")
    appendLine("- JDK ${env.jdkVersion}, ${env.vmNameAndVersion}")
    appendLine("- Разогрев — ${env.warmup.iterations} × ${env.warmup.time}")
    appendLine("- Измерение — ${env.measurement.iterations} × ${env.measurement.time}")
    appendLine("- Число запусков JVM — ${env.fork.value}")
    if (env.fork.args.isNotEmpty()) {
      appendLine("- Параметры JVM — `${env.fork.args.joinToString(" ")}`")
    }
    appendLine()
    appendLine("## Результаты")
    appendLine()
    appendLine("| Генератор | Среднее время, мкс/оп | Выделено памяти, КиБ/оп |")
    appendLine("|---|---:|---:|")
    for (row in data.benchmarks) {
      val time = "%.6f".format(Locale.ROOT, row.avgTimeUs)
      val memory = row.allocBytes?.let { "%.3f".format(Locale.ROOT, it / 1024.0) } ?: "нет данных"
      appendLine("| ${row.name} - _${row.title}_ | $time | $memory |")
    }
  }
}
