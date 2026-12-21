package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генератора СНИЛС — [SnilsGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class SnilsGeneratorTest : GeneratorStrTest(SnilsGenerator()) {

  @TestFactory
  internal fun `Should return in correct format`() = testsOnDistanceToClipboard { snils ->
    snils shouldMatch Regex("^[0-9]{3}-[0-9]{3}-[0-9]{3} [0-9]{2}$")
  }

  @TestFactory
  internal fun `Should contains correct checkDigits`() = testsOnDistanceToClipboard { snils ->
    snils.shouldHaveValidSnilsChecksum()
  }
}

/** Сверяет две контрольные цифры с суммой по девяти цифрам номера слева направо. */
internal fun String.shouldHaveValidSnilsChecksum() {
  assertTrue(matches(Regex("[0-9]{3}-[0-9]{3}-[0-9]{3} [0-9]{2}")), this)
  val digits = substringBefore(' ').replace("-", "")
  val sum = digits.indices.sumOf { digits[it].digitToInt() * (9 - it) }
  assertEquals(sum % 101 % 100, takeLast(2).toInt())
}
