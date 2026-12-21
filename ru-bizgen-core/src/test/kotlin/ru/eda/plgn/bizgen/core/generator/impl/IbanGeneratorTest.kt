package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldHaveLength
import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.parallel.Isolated
import org.junit.jupiter.api.util.DefaultLocale
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest
import java.math.BigInteger

/**
 * Тесты для генераторов IBAN.
 *
 * @author Dmitry_Emelyanenko
 */
@Isolated("В тестах российских реквизитов меняется локаль JVM")
internal class IbanGeneratorTest {

  @Nested
  @DisplayName("Testing scope: IbanRuGenerator")
  inner class IbanRuGeneratorCases : GeneratorStrTest(IbanRuGenerator()) {

    @TestFactory
    internal fun `Should generate a valid Russian IBAN format (33 chars)`() = testsOnDistanceToClipboard { iban ->
      iban shouldHaveLength 33
      iban shouldMatch Regex("^RU\\d{31}$")
    }

    @Test
    internal fun `Should return an editor-escaped Russian IBAN`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("^\"RU\\d{31}\"$")
    }

    @TestFactory
    internal fun `Should pass mod-97 validation`() = testsOnDistanceToClipboard { iban ->
      validateIbanMod97(iban) shouldBe true
    }

    @Test
    @DisplayName("Эталон SWIFT сохраняет БИК и клиентский счёт")
    internal fun swiftExample() {
      val iban = IbanRuGenerator.IbanGenerator.generateRussianIBAN("40817810538091310419", "044525225")
      assertEquals("RU0304452522540817810538091310419", iban)
    }

    @Test
    @DisplayName("БИК с одинаковыми последними пятью цифрами остаются различимыми")
    internal fun preserveBankAndAccount() {
      val account = "40817810538091310419"
      for (bik in listOf("044525225", "040125225")) {
        val iban = IbanRuGenerator.IbanGenerator.generateRussianIBAN(account, bik)
        assertEquals(bik, iban.substring(4, 13))
        assertEquals(account, iban.substring(13))
        assertTrue(validateIbanMod97(iban))
      }
    }

    @Test
    @DisplayName("Каждое поле проверяется на длину и цифры ASCII")
    internal fun invalidBankDetails() {
      val account = "40817810538091310419"
      for (bik in listOf("04452522", "04452522А", "04452522٥")) {
        assertThrows<IllegalArgumentException> { IbanRuGenerator.IbanGenerator.generateRussianIBAN(account, bik) }
      }
      for (invalid in listOf(account.drop(1), account + "0", account.dropLast(1) + "A", account.dropLast(1) + "٩")) {
        assertThrows<IllegalArgumentException> { IbanRuGenerator.IbanGenerator.generateRussianIBAN(invalid, "044525225") }
      }
    }

    @Test
    @DefaultLocale("ru-RU")
    @DisplayName("Реквизиты согласованы в русской локали")
    internal fun russianLocale() = checkBankDetails()

    @Test
    @DefaultLocale("ar-EG")
    @DisplayName("Реквизиты остаются в ASCII в арабской локали")
    internal fun arabicLocale() = checkBankDetails()

    private fun checkBankDetails() {
      val account = BankAccountGenerator().generate().toClipboard
      assertTrue(account.matches(Regex("^30101810[0-9]{12}$")), account)
      BankAccountGenerator.randomCorrespondentAccount("044525007").shouldMatchCorrespondentAccount("044525007")

      val iban = generator.generate().toClipboard
      assertTrue(iban.matches(Regex("^RU[0-9]{31}$")), iban)
      iban.substring(13).shouldMatchCorrespondentAccount(iban.substring(4, 13))
      assertTrue(validateIbanMod97(iban))
    }
  }

  @Nested
  @DisplayName("Testing scope: IbanTurkishGenerator")
  inner class IbanTurkishGeneratorCases : GeneratorStrTest(IbanTurkishGenerator()) {

    @TestFactory
    internal fun `Should generate a valid Turkish IBAN format (26 chars)`() = testsOnDistanceToClipboard { iban ->
      iban shouldHaveLength 26
      iban shouldMatch Regex("^TR\\d{24}$")
    }

    @Test
    internal fun `Should return an editor-escaped Turkish IBAN`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("^\"TR\\d{24}\"$")
    }

    @TestFactory
    internal fun `Should pass mod-97 validation`() = testsOnDistanceToClipboard { iban ->
      validateIbanMod97(iban) shouldBe true
    }
  }
}

/** Проверяет остаток по полной строке IBAN после переноса кода страны и контрольных цифр. */
internal fun validateIbanMod97(iban: String): Boolean {
  val moved = iban.substring(4) + iban.substring(0, 4)
  val numeric = moved.map { char ->
    if (char.isLetter()) (char.uppercaseChar() - 'A' + 10).toString()
    else char.toString()
  }.joinToString("")
  return BigInteger(numeric).mod(BigInteger("97")).toInt() == 1
}
