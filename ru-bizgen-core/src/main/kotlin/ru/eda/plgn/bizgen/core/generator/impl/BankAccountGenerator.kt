package ru.eda.plgn.bizgen.core.generator.impl

import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator.GeneratorStr
import ru.eda.plgn.bizgen.core.generator.impl.BikGenerator.Companion.randomBik
import ru.eda.plgn.bizgen.core.utils.AccountKeyAlgorithm
import kotlin.random.Random

/**
 * Генератор синтетических рублёвых корреспондентских счетов.
 *
 * В формате `30101810 K 0000 NNNN BBB` цифра K — контрольный ключ, номер подразделения нулевой,
 * NNNN — случайная часть номера, BBB — последние три цифры БИК.
 * Для БИК `044525225` и номера `0007` получается `30101810500000007225`.
 *
 * @author Dmitry_Emelyanenko
 */
class BankAccountGenerator : GeneratorStr {
  /** Дистанция уникальности при независимом выборе БИК для каждого счёта. */
  override val uniqueDistance: Int = 130

  /** Возвращает корреспондентский счёт для случайного БИК. */
  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(data = randomCorrespondentAccount(randomBik()))

  /** Формирование корреспондентского счёта для заданного банка. */
  companion object {

    /**
     * Генерирует двадцатизначный корреспондентский счёт по БИК [bik].
     *
     * @throws IllegalArgumentException если БИК не состоит из девяти цифр
     */
    fun randomCorrespondentAccount(bik: String): String = correspondentAccount(bik, Random.nextInt(10_000))

    /** Формирует счёт для БИК [bik] и четырёхзначной части порядкового номера [number]. */
    internal fun correspondentAccount(bik: String, number: Int): String {
      require(bik.length == 9 && bik.all { it.isDigit() }) { "БИК должен содержать ровно 9 цифр" }
      require(number in 0..9999) { "Номер должен быть в диапазоне 0…9999" }

      val serial = number.toString().padStart(4, '0')
      val suffix = buildString(3) {
        for (digit in bik.takeLast(3)) append(digit.digitToInt())
      }
      // Между префиксом и номером стоят нулевой ключ и четыре нуля подразделения.
      val accountWithK0 = "3010181000000$serial$suffix"
      val key = AccountKeyAlgorithm.calculateControlKey(bik, accountWithK0, isRkc = true)
      return accountWithK0.replaceRange(8, 9, key.toString())
    }
  }
}
