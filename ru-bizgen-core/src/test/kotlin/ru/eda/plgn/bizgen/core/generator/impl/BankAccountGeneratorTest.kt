package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldHaveLength
import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генератора корреспондентских счетов - [BankAccountGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class BankAccountGeneratorTest : GeneratorStrTest(BankAccountGenerator()) {

  @TestFactory
  internal fun `Should generate a valid correspondent account format of 20 digits`() = testsOnDistanceToClipboard { account ->
    account shouldHaveLength 20
    account shouldMatch Regex("^\\d{20}$")
  }

  @TestFactory
  internal fun `Should generate an account starting with 30101810`() = testsOnDistanceToClipboard { account ->
    account shouldMatch Regex("^30101810\\d{12}$")
  }

  @Test
  internal fun `Should return a result escaped for the editor`() {
    val result = generator.generate()

    result.toEditor shouldMatch Regex("^\"\\d{20}\"$")
  }

  @Test
  @DisplayName("Суффикс и ключ коррсчёта соответствуют переданному БИК")
  internal fun accountForBik() {
    val bik = "044525225"
    BankAccountGenerator.randomCorrespondentAccount(bik).shouldMatchCorrespondentAccount(bik)
  }

  @Test
  @DisplayName("Ведущие нули в окончании БИК сохраняются")
  internal fun leadingZeros() {
    for (bik in listOf("044525007", "044525000")) {
      BankAccountGenerator.randomCorrespondentAccount(bik).shouldMatchCorrespondentAccount(bik)
    }
  }

  @Test
  @DisplayName("Неполный БИК и БИК с буквой отклоняются")
  internal fun invalidBik() {
    for (bik in listOf("04452522", "04452522A")) {
      assertThrows<IllegalArgumentException> { BankAccountGenerator.randomCorrespondentAccount(bik) }
    }
  }

  @Test
  @DisplayName("Номер занимает четыре цифры и не меняет суффикс")
  internal fun serialRange() {
    val bik = "044525225"
    assertEquals("30101810500000007225", BankAccountGenerator.correspondentAccount(bik, 7))
    for (number in listOf(0, 9999)) {
      val account = BankAccountGenerator.correspondentAccount(bik, number)
      assertEquals(number, account.substring(13, 17).toInt())
      account.shouldMatchCorrespondentAccount(bik)
    }
    for (number in listOf(-1, 10_000)) {
      assertThrows<IllegalArgumentException> { BankAccountGenerator.correspondentAccount(bik, number) }
    }
  }

  @Test
  @DisplayName("Для одного БИК доступны все десять тысяч номеров")
  internal fun distinctSerials() {
    val accounts = (0..9999).map { BankAccountGenerator.correspondentAccount("044525225", it) }
    assertEquals(10_000, accounts.toSet().size)
  }

  @Test
  @DisplayName("Десятичные цифры БИК преобразуются в ASCII")
  internal fun unicodeBik() {
    BankAccountGenerator.randomCorrespondentAccount("٠٤٤٥٢٥٠٠٧").shouldMatchCorrespondentAccount("044525007")
  }
}

/** Проверяет весь счёт с уже проставленным ключом независимо от расчёта при генерации. */
internal fun String.shouldMatchCorrespondentAccount(bik: String) {
  assertEquals(bik.takeLast(3), takeLast(3))
  assertTrue(matches(Regex("^30101810[0-9]0000[0-9]{7}$")), this)
  val digits = "0" + bik.substring(4, 6) + this
  val weights = intArrayOf(7, 1, 3)
  val sum = digits.indices.sumOf { digits[it].digitToInt() * weights[it % 3] }
  assertEquals(0, sum % 10)
}
