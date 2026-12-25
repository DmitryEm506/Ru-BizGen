package ru.eda.plgn.bizgen.core.fixture

import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val countryPattern = Regex(
  """Country\(code=[0-9]{3}, alpha2Code=[A-Z]{2}, alpha3Code=[A-Z]{3}, name=[А-ЯЁ \-().,']+, engName=[A-Z \-.,()']+\)"""
)

/** Проверяет полную строку страны, включая запись кодов и принадлежность справочнику. */
fun assertValidCountry(value: String, countries: Collection<String>) {
  assertTrue(countryPattern.matches(value), value)
  assertTrue(value in countries, value)
}

/** Сверяет две записи с ведущими нулями и запятыми в названиях в полном наборе стран. */
fun assertCountryDirectory(countries: Collection<String>) {
  assertTrue("Country(code=004, alpha2Code=AF, alpha3Code=AFG, name=АФГАНИСТАН, engName=AFGHANISTAN)" in countries)
  val bonaire = "Country(code=535, alpha2Code=BQ, alpha3Code=BES, name=БОНЕЙР, СИНТ-ЭСТАТИУС И САБА, engName=BONAIRE, SINT EUSTATIUS AND SABA)"
  assertTrue(bonaire in countries)
}

private val addressFields = listOf(
  "zipCode", "region", "city", "district", "street", "houseNum", "building", "floor", "apartment", "postOfficeBox"
)
private val latinName = Regex("[A-Z][A-Z -]*")
private val number = Regex("[1-9][0-9]*")

/** Проверяет порядок полей адреса и повторное использование их значений в полной записи. */
fun assertValidAddress(value: String) {
  assertTrue(value.startsWith("Address(") && value.endsWith(')'), value)
  val body = value.removeSurrounding("Address(", ")")
  val parts = body.substringBefore(", fullAddress=").split(", ")
  assertEquals(addressFields, parts.map { it.substringBefore('=') }, value)
  val fields = parts.associate { it.substringBefore('=') to it.substringAfter('=', "") }
  val zip = fields.getValue("zipCode")
  assertTrue(zip.matches(Regex("[0-9]{6}")), value)
  for (key in listOf("region", "city", "district", "street")) {
    assertTrue(latinName.matches(fields.getValue(key)), value)
  }
  assertTrue(fields.getValue("building").matches(Regex("[A-Z]+ [A-Z0-9]+")), value)
  fun checkNumber(text: String, max: Int) {
    assertTrue(number.matches(text) && text.toInt() in 1..max, value)
  }
  checkNumber(fields.getValue("houseNum"), 200)
  checkNumber(fields.getValue("floor"), 20)
  checkNumber(fields.getValue("apartment"), 300)
  val box = fields.getValue("postOfficeBox")
  assertTrue(box.startsWith("P.O. BOX "), value)
  checkNumber(box.removePrefix("P.O. BOX "), 500)

  val expected = listOf(
    zip, fields.getValue("region"), fields.getValue("city"), fields.getValue("district") + " DISTRICT",
    fields.getValue("street") + " ST.", "BLD. " + fields.getValue("houseNum"), fields.getValue("building"),
    "APT. " + fields.getValue("apartment"), box
  )
  assertEquals(expected.joinToString(", "), body.substringAfter(", fullAddress=", ""), value)
}
