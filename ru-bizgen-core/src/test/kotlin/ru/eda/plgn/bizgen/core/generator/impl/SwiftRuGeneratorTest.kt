package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.fixture.assertValidSwift8
import ru.eda.plgn.bizgen.core.fixture.assertValidSwift11
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Tests for Russian SWIFT code generators — [Swift8RuGenerator], [Swift11RuGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class SwiftRuGeneratorTest {
  private val codes = Swift8RuGenerator().distinctValues

  @Test
  @DisplayName("Суффикс SWIFT начинается с 001 и заканчивается на 999")
  fun branchSuffixBounds() {
    val prefix = codes.first()
    assertValidSwift11(prefix + "001", codes)
    assertValidSwift11(prefix + "999", codes)
    assertThrows<AssertionError> { assertValidSwift11(prefix + "000", codes) }
  }

  @Nested
  @DisplayName("Testing scope: Swift8RuGenerator")
  inner class Swift8RuGeneratorCases : GeneratorStrTest(Swift8RuGenerator()) {

    @TestFactory
    internal fun `Should generate a valid SWIFT code of length 8`() = testsOnDistanceToClipboard(50) { swift ->
      assertValidSwift8(swift, codes)
    }

    @TestFactory
    internal fun `Should generate a Russian SWIFT code (positions 4-6 = RU)`() = testsOnDistanceToClipboard(50) { swift ->
      swift.substring(4, 6) shouldBe "RU"
    }

    @Test
    internal fun `Should return an editor-escaped SWIFT code`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("^\"[A-Z0-9]{8}\"$")
    }
  }

  @Nested
  @DisplayName("Testing scope: Swift11RuGenerator")
  inner class Swift11RuGeneratorCases : GeneratorStrTest(Swift11RuGenerator()) {

    @TestFactory
    internal fun `Should generate a valid SWIFT code of length 11`() = testsOnDistanceToClipboard { swift ->
      assertValidSwift11(swift, codes)
    }

    @TestFactory
    internal fun `Should generate a Russian SWIFT code (positions 4-6 = RU)`() = testsOnDistanceToClipboard { swift ->
      swift.substring(4, 6) shouldBe "RU"
    }

    @TestFactory
    internal fun `Should generate a SWIFT branch code (last 3 digits)`() = testsOnDistanceToClipboard(50) { swift ->
      swift.substring(8, 11) shouldMatch Regex("^\\d{3}$")
    }

    @Test
    internal fun `Should return an editor-escaped SWIFT code`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("^\"[A-Z0-9]{8}\\d{3}\"$")
    }
  }
}
