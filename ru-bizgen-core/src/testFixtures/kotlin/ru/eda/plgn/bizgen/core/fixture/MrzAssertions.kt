package ru.eda.plgn.bizgen.core.fixture

import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Эталонные написания из согласованных таблиц, независимые от генератора. */
object ExpectedNames {
  private val tables = checkNotNull(javaClass.getResourceAsStream("/directory.md")).bufferedReader().use { reader ->
    reader.readLines().filter { it.startsWith("| ") && !it.contains("| M |") }
      .map { row -> row.trim('|').split('|').map(String::trim) }
  }

  private val namesBySex = listOf('M', 'F').associateWith { entries(tables.take(50), it) }
  private val surnamesBySex = listOf('M', 'F').associateWith { entries(tables.drop(50), it) }

  /** Кириллические имена и их латинские написания для указанной группы. */
  fun givenNames(sex: Char): Map<String, String> = namesBySex.getValue(sex)

  /** Кириллические фамилии и их латинские написания для указанной группы. */
  fun surnames(sex: Char): Map<String, String> = surnamesBySex.getValue(sex)

  private fun entries(rows: List<List<String>>, sex: Char): Map<String, String> {
    val i = if (sex == 'M') 0 else 2
    return rows.associate { it[i] to it[i + 1] }
  }
}

private val firstPart = Regex("P<RUS([A-Z]+)<<([A-Z]+)<*")
private val secondPart = Regex("7[01][0-9]{8}RUS[0-9]{7}[MF][0-9]{23}")

/** Проверяет формат и пять контрольных цифр независимо от данных владельца. */
fun assertMrzFields(mrz: String) {
  assertEquals(88, mrz.length)
  assertTrue(firstPart.matches(mrz.take(44)), mrz)
  val line = mrz.drop(44)
  assertTrue(secondPart.matches(line), line)
  assertEquals(mrzCheckDigit(line.take(9)), line[9])
  assertEquals(mrzCheckDigit(line.substring(13, 19)), line[19])
  assertEquals(mrzCheckDigit(line.substring(21, 27)), line[27])
  assertEquals(mrzCheckDigit(line.substring(28, 42)), line[42])
  assertEquals(mrzCheckDigit(line.take(10) + line.substring(13, 20) + line.substring(21, 43)), line[43])
}

/** Проверяет обе части MRZ, включая соответствие имени и формы фамилии полу владельца. */
fun assertValidMrz(mrz: String) {
  assertMrzFields(mrz)
  val fields = checkNotNull(firstPart.matchEntire(mrz.take(44))).groupValues
  val surname = fields[1]
  val name = fields[2]
  val sex = mrz[44 + 20]
  assertTrue(surname in ExpectedNames.surnames(sex).values, "$surname, $sex")
  assertTrue(name in ExpectedNames.givenNames(sex).values, "$name, $sex")
}

/** Пересчитывает контрольную цифру цифровых полей второй части MRZ. */
fun mrzCheckDigit(input: String): Char {
  val weights = intArrayOf(7, 3, 1)
  val sum = input.indices.sumOf { input[it].digitToInt() * weights[it % weights.size] }
  return (sum % 10).digitToChar()
}
