package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.fixture.shouldHaveValidSnilsChecksum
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

  @Test
  @DisplayName("Верная контрольная сумма не заменяет разделители")
  fun missingSeparators() {
    "337-212-737 58".shouldHaveValidSnilsChecksum()
    assertThrows<AssertionError> { "33721273758".shouldHaveValidSnilsChecksum() }
  }
}
