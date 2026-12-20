package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldHaveLength
import io.kotest.matchers.string.shouldMatch
import io.kotest.matchers.string.shouldStartWith
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator.GeneratorStr
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генератора БИК - [BikGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class BikGeneratorTest : GeneratorStrTest(BikGenerator()) {

  @Test
  @DisplayName("Повтор БИК допустим, ошибка формата обнаруживается")
  fun repeatedBik() {
    fun checkSeries(vararg values: String) {
      val input = values.iterator()
      val source = object : GeneratorStr {
        override val uniqueDistance = values.size
        override fun generate() = GeneratorResultWithEscape(input.next())
      }
      val fixture = object : GeneratorStrTest(source) {
        fun series() = testsOnDistanceToClipboard { assertTrue(it.matches(Regex("^04[0-9]{7}$"))) }
      }
      fixture.series().forEach { it.executable.execute() }
    }
    repeat(2) { checkSeries("044525225", "044525225") }
    assertThrows<AssertionError> { checkSeries("044525225", "04452") }
  }

  @TestFactory
  internal fun `Should generate a BIK of length 9`() = testsOnDistanceToClipboard { bik ->
    bik shouldHaveLength 9
    bik shouldMatch Regex("^\\d{9}$")
  }

  @TestFactory
  internal fun `Should generate a BIK starting with 04`() = testsOnDistanceToClipboard { bik ->
    bik shouldStartWith "04"
  }

  @Test
  internal fun `Should return a result escaped for the editor`() {
    val result = generator.generate()

    result.toEditor shouldMatch Regex("^\"\\d{9}\"$")
  }
}
