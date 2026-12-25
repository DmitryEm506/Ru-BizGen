package ru.eda.plgn.bizgen.core.fixture

import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Сверяет формат СНИЛС и две контрольные цифры с суммой по девяти цифрам слева направо. */
fun String.shouldHaveValidSnilsChecksum() {
  assertTrue(matches(Regex("[0-9]{3}-[0-9]{3}-[0-9]{3} [0-9]{2}")), this)
  val digits = substringBefore(' ').replace("-", "")
  val sum = digits.indices.sumOf { digits[it].digitToInt() * (9 - it) }
  assertEquals(sum % 101 % 100, takeLast(2).toInt())
}

/** Проверяет формат самостоятельного КПП без привязки к ИНН. */
fun assertValidKpp(value: String) {
  assertTrue(value.matches(Regex("[0-9]{9}")), value)
}

/** Проверяет формат российского SWIFT-8 и наличие кода в справочнике. */
fun assertValidSwift8(value: String, codes: Collection<String>) {
  assertTrue(value.matches(Regex("[A-Z]{4}RU[A-Z0-9]{2}")), value)
  assertTrue(value in codes, value)
}

/** Сверяет справочный префикс и цифровой суффикс SWIFT-11. */
fun assertValidSwift11(value: String, codes: Collection<String>) {
  assertValidSwift8(value.take(8), codes)
  val suffix = value.drop(8)
  assertTrue(suffix.matches(Regex("[0-9]{3}")) && suffix != "000", value)
}
