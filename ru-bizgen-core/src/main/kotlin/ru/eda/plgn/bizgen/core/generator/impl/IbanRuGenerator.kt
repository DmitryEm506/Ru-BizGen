package ru.eda.plgn.bizgen.core.generator.impl

import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator.GeneratorStr
import ru.eda.plgn.bizgen.core.generator.impl.IbanRuGenerator.IbanGenerator.generateRussianIBAN
import java.math.BigInteger

/**
 * Генератор российского IBAN из 33 символов по [реестру SWIFT](https://www.swift.com/sites/default/files/files/iban-registry_4.pdf#page=78).
 *
 * После RU и двух контрольных цифр следуют полный БИК (9 цифр) и счёт (20 цифр).
 * Генератор использует корреспондентский счёт того же банка. В эталоне SWIFT указан клиентский счёт.
 *
 * @author Dmitry_Emelyanenko
 */
class IbanRuGenerator : GeneratorStr {
  /** Дистанция уникальности при независимом выборе БИК для каждого IBAN. */
  override val uniqueDistance: Int = 130

  /** Возвращает IBAN со случайным БИК и соответствующим ему корреспондентским счётом. */
  override fun generate(): GeneratorResult<String> {
    val bik = BikGenerator.randomBik()
    val accountNumber = BankAccountGenerator.randomCorrespondentAccount(bik)
    return GeneratorResultWithEscape(data = generateRussianIBAN(accountNumber, bik))
  }

  /** Сборка российского IBAN по готовым реквизитам. */
  internal object IbanGenerator {

    /** Сохраняет в BBAN исходные [bik] и [accountNumber], включая ведущие нули. */
    fun generateRussianIBAN(accountNumber: String, bik: String): String {
      require(bik.length == 9 && bik.all { it in '0'..'9' }) { "БИК должен содержать 9 цифр ASCII" }
      require(accountNumber.length == 20 && accountNumber.all { it in '0'..'9' }) {
        "Номер счёта должен содержать 20 цифр ASCII"
      }

      val bban = bik + accountNumber
      // Для расчёта mod 97 переносим RU00 в конец и заменяем R на 27, U на 30.
      val remainder = BigInteger(bban + "273000").mod(BigInteger("97")).toInt()
      val controlNumber = (98 - remainder).toString().padStart(2, '0')
      return "RU$controlNumber$bban"
    }
  }
}
