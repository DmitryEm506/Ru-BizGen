package ru.eda.plgn.bizgen.perf.jmh.report

import ru.eda.plgn.bizgen.perf.jmh.report.service.JmhReportExtractor
import ru.eda.plgn.bizgen.perf.jmh.report.service.ReportConverter
import ru.eda.plgn.bizgen.perf.jmh.report.service.ReportMdConfigurer
import java.io.File

/** Принимает пути JSON и Markdown. Флаг `--sample` разрешает выборочный отчёт. */
fun main(args: Array<String>) {
  require(args.size == 2 || (args.size == 3 && args.last() == "--sample")) {
    "Ожидаются пути входного JSON и выходного Markdown, затем необязательный флаг --sample"
  }
  val source = JmhReportExtractor.parse(File(args[0]).readText())
  val report = ReportConverter.toResultReport(source, sample = args.size == 3)
  val content = ReportMdConfigurer.configureMd(report)
  val output = File(args[1])
  output.parentFile?.mkdirs()
  output.writeText(content)
  println("Отчёт JMH сохранён в ${output.absolutePath}")
}
