package ru.eda.plgn.bizgen.core.generator.impl

import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.fixture.assertCountryDirectory
import ru.eda.plgn.bizgen.core.fixture.assertValidCountry
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генератора стран - [CountryGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class CountryGeneratorTest : GeneratorStrTest(CountryGenerator()) {

  private val countries = CountryGenerator().distinctValues

  @TestFactory
  @DisplayName("Буфер получает полную запись из справочника")
  fun clipboardCountry() = testsOnDistanceToClipboard(500) {
    assertValidCountry(it, countries)
  }

  @Test
  @DisplayName("Все страны сохраняют формат кодов и названий")
  fun countryDirectory() {
    assertCountryDirectory(countries)
    countries.forEach { assertValidCountry(it, countries) }
    assertThrows<AssertionError> { assertValidCountry("Россия (RU, RUS, 643)", countries) }
  }
}
