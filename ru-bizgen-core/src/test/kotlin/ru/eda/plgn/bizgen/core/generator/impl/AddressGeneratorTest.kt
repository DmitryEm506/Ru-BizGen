package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.fixture.assertValidAddress
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генератора адресов - [AddressGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class AddressGeneratorTest : GeneratorStrTest(AddressGenerator()) {

  @TestFactory
  @DisplayName("Поля адреса согласованы с полной записью")
  fun addressFields() = testsOnDistanceToClipboard(test = ::assertValidAddress)

  @Test
  @DisplayName("Проверка замечает подмену квартиры только в полной записи")
  fun mismatchedApartment() {
    val address = "Address(zipCode=001234, region=REPUBLIC OF TATARSTAN, city=KAZAN, district=CENTRAL, street=MIRA, " +
      "houseNum=7, building=BLOCK A, floor=2, apartment=15, postOfficeBox=P.O. BOX 9, " +
      "fullAddress=001234, REPUBLIC OF TATARSTAN, KAZAN, CENTRAL DISTRICT, MIRA ST., BLD. 7, BLOCK A, APT. 15, P.O. BOX 9)"
    assertValidAddress(address)
    assertThrows<AssertionError> { assertValidAddress(address.replace("APT. 15", "APT. 16")) }
  }

  @Test
  internal fun `Should return a result containing editor annotations`() {
    val result = generator.generate()

    result.toEditor shouldContain "zipCode"
    result.toEditor shouldContain "region"
    result.toEditor shouldContain "city"
    result.toEditor shouldContain "street"
  }
}
