package ru.eda.plgn.bizgen.core.generator.impl

import ru.eda.plgn.bizgen.core.generator.DictionaryGenerator
import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import java.io.InputStream

/**
 * ОКТМО муниципальных образований, в состав которых входят города из среза Росстата от 01.10.2026.
 * Каждый восьмизначный код равновероятен независимо от числа городов.
 *
 * @author Dmitry_Emelyanenko
 */
class Oktmo8Generator : DictionaryGenerator {
  override val distinctValues: List<String> get() = OktmoDirectory.codes8

  override val uniqueDistance: Int = 10

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(distinctValues.random())
}

/**
 * Одиннадцатизначные коды всех городов раздела 2 ОКТМО Росстата от 01.10.2026.
 * Города с одинаковым названием сохраняют собственные коды.
 *
 * @author Dmitry_Emelyanenko
 */
class Oktmo11Generator : DictionaryGenerator {
  override val distinctValues: List<String> get() = OktmoDirectory.codes11

  override val uniqueDistance: Int = 10

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(distinctValues.random())
}

private const val CITIES = "oktmo-cities.txt"

private object OktmoDirectory {
  val codes11 = readOktmoCities(OktmoDirectory::class.java.getResourceAsStream(CITIES))
  val codes8: List<String> = java.util.List.copyOf(codes11.map { it.take(8) }.distinct())
}

/** Читает отсортированные коды городов и закрывает поток ресурса. */
internal fun readOktmoCities(stream: InputStream?): List<String> {
  val input = checkNotNull(stream) { "Не найден ресурс $CITIES" }
  val codes = input.bufferedReader().use { it.readLines() }
  check(codes.isNotEmpty()) { "Пустой ресурс $CITIES" }
  codes.forEachIndexed { index, code ->
    check(code.length == 11 && code.all { it in '0'..'9' } && (index == 0 || code > codes[index - 1])) {
      "Некорректный код или порядок строк в $CITIES, строка ${index + 1}"
    }
  }
  return java.util.List.copyOf(codes)
}
