package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldHaveLength
import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генераторов ОКТМО — [Oktmo8Generator], [Oktmo11Generator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class OktmoGeneratorTest {

  private val municipalities = Oktmo8Generator().distinctValues
  private val cities = Oktmo11Generator().distinctValues

  @Test
  internal fun `Should identify missing or invalid city resources`() {
    for (text in listOf(null, "", "123", "0170100000А", "01701000001\n01701000001", "57504000001\n01701000001")) {
      val error = assertThrows<IllegalStateException> { readOktmoCities(text?.byteInputStream()) }
      assertTrue(error.message.orEmpty().contains("oktmo-cities.txt"))
    }
  }

  @Test
  internal fun `Should count the municipality of Berezniki and Usolye once`() {
    assertTrue(cities.containsAll(listOf("57504000001", "57504000006")))
    assertEquals(1, municipalities.count { it == "57504000" })
  }

  @Test
  internal fun `Should distinguish Oryol and Berezniki`() {
    assertTrue(municipalities.containsAll(listOf("54701000", "57504000")))
    assertTrue(cities.containsAll(listOf("54701000001", "57504000001")))
    assertFalse(municipalities.contains("57402000"))
  }

  @Test
  internal fun `Should resolve repeated names and exclude non-city Shcherbinka`() {
    // Солнечногорск, Чехов, Ногинск и Сергиев Посад.
    for (code in listOf("46771000001", "46584000001", "46751000001", "46728000001")) {
      assertEquals(1, cities.count { it == code })
    }
    assertFalse(municipalities.contains("45932000"))
    assertFalse(cities.contains("46709000761"))
  }

  @Test
  internal fun `Should keep Kirov in both regions`() {
    assertTrue(cities.containsAll(listOf("29514000001", "33701000001")))
    assertTrue(municipalities.containsAll(listOf("29514000", "33701000")))
  }

  @Test
  internal fun `Should support ten independent draws at the 95 percent threshold`() {
    for (generator in listOf(Oktmo8Generator(), Oktmo11Generator())) {
      assertEquals(10, generator.uniqueDistance)
      val size = generator.distinctValues.size.toDouble()
      val probability = (0 until generator.uniqueDistance).fold(1.0) { p, i -> p * (size - i) / size }
      assertTrue(probability >= 0.95)
    }
  }

  @Nested
  @DisplayName("Testing scope: Oktmo8Generator")
  inner class Oktmo8GeneratorCases : GeneratorStrTest(Oktmo8Generator()) {

    @TestFactory
    internal fun `Should generate a valid 8-digit OKTMO`() = testsOnDistanceToClipboard { oktmo ->
      oktmo shouldHaveLength 8
      oktmo shouldMatch Regex("""^\d{8}$""")
    }

    @Test
    internal fun `Should return an editor-escaped OKTMO`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("^\"\\d{8}\"$")
    }
  }

  @Nested
  @DisplayName("Testing scope: Oktmo11Generator")
  inner class Oktmo11GeneratorCases : GeneratorStrTest(Oktmo11Generator()) {

    @TestFactory
    internal fun `Should generate a valid 11-digit OKTMO`() = testsOnDistanceToClipboard { oktmo ->
      oktmo shouldHaveLength 11
      oktmo shouldMatch Regex("""^\d{11}$""")
    }
  }
}
