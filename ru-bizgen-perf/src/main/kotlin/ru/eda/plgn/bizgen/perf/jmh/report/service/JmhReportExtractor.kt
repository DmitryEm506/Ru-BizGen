package ru.eda.plgn.bizgen.perf.jmh.report.service

import kotlinx.serialization.json.Json
import ru.eda.plgn.bizgen.perf.jmh.report.data.JmhSourceReportResult

/** Чтение используемых полей JSON из отчёта JMH. */
object JmhReportExtractor {
  private val json = Json { ignoreUnknownKeys = true }

  /** Извлекает результаты бенчмарков из содержимого файла [content]. */
  fun parse(content: String): List<JmhSourceReportResult> = json.decodeFromString(content)
}
