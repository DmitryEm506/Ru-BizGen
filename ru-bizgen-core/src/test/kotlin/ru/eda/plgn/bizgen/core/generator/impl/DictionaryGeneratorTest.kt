package ru.eda.plgn.bizgen.core.generator.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.generator.DictionaryGenerator
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider
import java.security.MessageDigest
import java.util.HexFormat

/** Снимки справочников должны содержать только различные строки в формате буфера. */
internal class DictionaryGeneratorTest {
  @Test
  @DisplayName("Справочники неизменяемы и содержат только разные значения")
  fun distinctValues() {
    val expected = mapOf(
      CountryGenerator::class to 246, Swift8RuGenerator::class to 100,
      Oktmo8Generator::class to 1128, Oktmo11Generator::class to 1232,
    )
    val dictionaries = GeneratorInfoProvider.generatorInfos.map { it.generator }.filterIsInstance<DictionaryGenerator>()
    assertEquals(expected.keys, dictionaries.map { it::class }.toSet())
    for (generator in dictionaries) {
      val values = generator.distinctValues
      assertEquals(expected.getValue(generator::class), values.size)
      assertEquals(values.size, values.distinct().size)
      assertTrue(generator.generate().toClipboard in values)
      assertThrows<UnsupportedOperationException> { (values as MutableList).clear() }
    }
  }

  @Test
  internal fun `Should match the complete city list from Rosstat`() {
    val cities = Oktmo11Generator().distinctValues
    assertEquals(1232, cities.size)
    assertSnapshot(cities, 11, "5b3a39ad426dfb08f298b25846f545c2c702fdfbe4ea5eb9c171a34a0bb508cf")
  }

  @Test
  internal fun `Should match all distinct municipality codes from Rosstat`() {
    val municipalities = Oktmo8Generator().distinctValues
    assertEquals(1128, municipalities.size)
    assertSnapshot(municipalities, 8, "ae739727ba6eac61dfdf702dc8ad29c50e92025b0e6fcafa05e4ebf162c8d7ee")
    assertEquals(Oktmo11Generator().distinctValues.map { it.take(8) }.distinct(), municipalities)
  }

  // Эталон получен из CSV Росстата от 01.10.2026, строки разделены LF на всех ОС.
  private fun assertSnapshot(values: List<String>, length: Int, expected: String) {
    val code = Regex("[0-9]{$length}")
    assertTrue(values.all { code.matches(it) })
    val bytes = values.joinToString("\n", postfix = "\n").toByteArray()
    assertEquals(expected, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))
  }
}
