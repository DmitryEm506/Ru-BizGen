package ru.eda.plgn.bizgen.core.generator.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.eda.plgn.bizgen.core.generator.GeneratorStr
import ru.eda.plgn.bizgen.core.utils.paddedDigits
import java.util.Locale

/** Проверки обоих представлений одного результата в отдельной JVM для каждой локали. */
internal class MachineDigitsTest {
  private val initialFormat = Locale.getDefault(Locale.Category.FORMAT)
  private val initialDefault = Locale.getDefault()

  @BeforeEach
  fun verifyLocale() {
    // При прямом запуске из IDE проверяем локаль самой IDE.
    val expected = System.getProperty("bizgen.expectedLocale", initialFormat.toLanguageTag())
    assertEquals(expected, initialFormat.toLanguageTag())
  }

  private fun GeneratorStr.checkResult(check: (String) -> Unit) {
    repeat(100) {
      val result = generate()
      assertTrue(Locale.getDefault() == initialDefault, "Генератор изменил локаль JVM")
      assertTrue(Locale.getDefault(Locale.Category.FORMAT) == initialFormat, "Генератор изменил локаль форматирования")
      val value = result.toClipboard
      val editor = result.toEditor
      for (text in listOf(value, editor)) {
        assertTrue(text.none { it.isDigit() && it !in '0'..'9' }, text)
      }
      if (this is AddressGenerator) {
        val numbers = Regex("[0-9]+")
        assertEquals(numbers.findAll(value).map { it.value }.toList(), numbers.findAll(editor).map { it.value }.toList())
        check(editor)
      } else {
        assertEquals("\"$value\"", editor)
      }
      check(value)
    }
  }

  @Test
  fun leadingZeros() {
    assertEquals("007", 7.paddedDigits(3))
    assertEquals("001234", 1234.paddedDigits(6))
    assertEquals("00", snilsCheckDigits(100))
    assertEquals("00", snilsCheckDigits(201))
  }

  @Test
  fun swift11() {
    val codes = Swift8RuGenerator().distinctValues
    Swift11RuGenerator().checkResult {
      assertTrue(it.take(8) in codes, it)
      assertTrue(it.drop(8).matches(Regex("[0-9]{3}")) && it.drop(8) != "000", it)
    }
  }

  @Test
  fun turkishIban() = IbanTurkishGenerator().checkResult {
    assertTrue(it.matches(Regex("TR[0-9]{2}[0-9]{5}0[0-9]{16}")), it)
    assertTrue(validateIbanMod97(it), it)
  }

  @Test
  fun correspondentAccount() {
    BankAccountGenerator().checkResult {
      assertTrue(it.matches(Regex("30101810[0-9]{12}")), it)
    }
    val bik = "044525007"
    val account = BankAccountGenerator.randomCorrespondentAccount(bik)
    account.shouldMatchCorrespondentAccount(bik)
    val iban = IbanRuGenerator.IbanGenerator.generateRussianIBAN(account, bik)
    assertEquals(bik + account, iban.drop(4))
    assertTrue(validateIbanMod97(iban), iban)
  }

  @Test
  fun russianIban() = IbanRuGenerator().checkResult {
    assertTrue(it.matches(Regex("RU[0-9]{31}")), it)
    it.drop(13).shouldMatchCorrespondentAccount(it.substring(4, 13))
    assertTrue(validateIbanMod97(it), it)
  }

  @Test
  fun kpp() = KppGenerator().checkResult {
    assertTrue(it.matches(Regex("[0-9]{4}[0-9]{2}[0-9]{3}")), it)
    assertTrue(it.substring(0, 2).toInt() in 1..99 && it.substring(2, 4).toInt() in 1..99, it)
    assertTrue(it.substring(4, 6).toInt() in 1..50, it)
  }

  @Test
  fun ogrnLegal() = OgrnLegalGenerator().checkResult {
    assertTrue(it.matches(Regex("[15][0-9]{12}")), it)
    assertEquals((it.take(12).toLong() % 11 % 10).toInt(), it.last().digitToInt())
  }

  @Test
  fun ogrnIp() = OgrnIpGenerator().checkResult {
    assertTrue(it.matches(Regex("3[0-9]{14}")), it)
    assertEquals((it.take(14).toLong() % 13 % 10).toInt(), it.last().digitToInt())
  }

  @Test
  fun snils() = SnilsGenerator().checkResult { it.shouldHaveValidSnilsChecksum() }

  @Test
  fun address() = AddressGenerator().checkResult {
    val zip = requireNotNull(Regex("""zipCode\s*=\s*"?([0-9]{6})\b""").find(it)) { it }.groupValues[1]
    assertTrue(Regex("""fullAddress\s*=\s*"?$zip,""").containsMatchIn(it), it)
  }

  @Test
  fun passportCompact() = PassportRuCompactGenerator().checkResult {
    assertTrue(it.matches(Regex("[0-9]{10}")), it)
  }

  @Test
  fun passportSpaced() = PassportRuSpacedGenerator().checkResult {
    assertTrue(it.matches(Regex("[0-9]{4} [0-9]{6}")), it)
  }

  @Test
  fun foreignPassport() = ForeignPassportRuNumberGenerator().checkResult {
    assertTrue(it.matches(Regex("7[01][0-9]{7}")), it)
  }

  @Test
  fun mrz() = ForeignPassportRuMrzGenerator().checkResult {
    assertTrue(it.take(44).matches(Regex("P<RUS[A-Z<]{39}")), it)
    val line = it.drop(44)
    assertTrue(line.matches(Regex("7[01][0-9]{8}RUS[0-9]{7}[MF][0-9]{23}")), line)
    assertEquals(mrzCheckDigit(line.take(9)), line[9])
    assertEquals(mrzCheckDigit(line.substring(13, 19)), line[19])
    assertEquals(mrzCheckDigit(line.substring(21, 27)), line[27])
    assertEquals(mrzCheckDigit(line.substring(28, 42)), line[42])
    val composite = line.take(10) + line.substring(13, 20) + line.substring(21, 43)
    assertEquals(mrzCheckDigit(composite), line[43])
  }
}
