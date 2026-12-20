package ru.eda.plgn.bizgen.core.generator.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.generator.DictionaryGenerator
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider

/** Снимки справочников должны содержать только различные строки в формате буфера. */
internal class DictionaryGeneratorTest {
  @Test
  @DisplayName("Размеры учитывают повторяющиеся ключи городов и одинаковые коды")
  fun distinctValues() {
    val expected = mapOf(
      CountryGenerator::class to 246, Swift8RuGenerator::class to 100,
      Oktmo8Generator::class to 136, Oktmo11Generator::class to 295,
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
    assertEquals(1, Oktmo8Generator().distinctValues.count { it == "57402000" })
  }
}
