package ru.eda.plgn.bizgen.core.generator.impl

import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator.GeneratorStr
import ru.eda.plgn.bizgen.core.generator.impl.OgrnGenerator.randomOgrnIp
import ru.eda.plgn.bizgen.core.generator.impl.OgrnGenerator.randomOgrnLegal
import ru.eda.plgn.bizgen.core.utils.paddedDigits
import kotlin.random.Random

/**
 * ОГРН ИП.
 *
 * **See Also:**
 * [Основной государственный регистрационный номер](https://ru.wikipedia.org/wiki/%D0%9E%D1%81%D0%BD%D0%BE%D0%B2%D0%BD%D0%BE%D0%B9_%D0%B3%D0%BE%D1%81%D1%83%D0%B4%D0%B0%D1%80%D1%81%D1%82%D0%B2%D0%B5%D0%BD%D0%BD%D1%8B%D0%B9_%D1%80%D0%B5%D0%B3%D0%B8%D1%81%D1%82%D1%80%D0%B0%D1%86%D0%B8%D0%BE%D0%BD%D0%BD%D1%8B%D0%B9_%D0%BD%D0%BE%D0%BC%D0%B5%D1%80)
 *
 * @author Dmitry_Emelyanenko
 */
class OgrnIpGenerator : GeneratorStr {
  override val uniqueDistance: Int = 130

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(data = randomOgrnIp())
}

/**
 * ОГРН ЮЛ.
 *
 * **See Also:**
 * [Основной государственный регистрационный номер](https://ru.wikipedia.org/wiki/%D0%9E%D1%81%D0%BD%D0%BE%D0%B2%D0%BD%D0%BE%D0%B9_%D0%B3%D0%BE%D1%81%D1%83%D0%B4%D0%B0%D1%80%D1%81%D1%82%D0%B2%D0%B5%D0%BD%D0%BD%D1%8B%D0%B9_%D1%80%D0%B5%D0%B3%D0%B8%D1%81%D1%82%D1%80%D0%B0%D1%86%D0%B8%D0%BE%D0%BD%D0%BD%D1%8B%D0%B9_%D0%BD%D0%BE%D0%BC%D0%B5%D1%80)
 *
 * @author Dmitry_Emelyanenko
 */
class OgrnLegalGenerator : GeneratorStr {
  override val uniqueDistance: Int = 130

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(data = randomOgrnLegal())
}

/**
 * ОГРН.
 *
 * **See Also:**
 * [Основной государственный регистрационный номер](https://ru.wikipedia.org/wiki/%D0%9E%D1%81%D0%BD%D0%BE%D0%B2%D0%BD%D0%BE%D0%B9_%D0%B3%D0%BE%D1%81%D1%83%D0%B4%D0%B0%D1%80%D1%81%D1%82%D0%B2%D0%B5%D0%BD%D0%BD%D1%8B%D0%B9_%D1%80%D0%B5%D0%B3%D0%B8%D1%81%D1%82%D1%80%D0%B0%D1%86%D0%B8%D0%BE%D0%BD%D0%BD%D1%8B%D0%B9_%D0%BD%D0%BE%D0%BC%D0%B5%D1%80)
 *
 * @author Dmitry_Emelyanenko
 */
private object OgrnGenerator {

  /** Random ogrn ip. */
  fun randomOgrnIp() = randomOgrnIp(null)

  /** Random ogrn legal. */
  fun randomOgrnLegal() = randomOgrnLegal(null)

  /**
   * Генерирует ОГРН для юридического лица (13 цифр)
   *
   * Формат: С ГГ КК ХХХХХ Ч.
   * - С (1 цифра) - признак отнесения (1, 5)
   * - ГГ (2 цифры) - год регистрации (00-99)
   * - КК (2 цифры) - код региона (01-99)
   * - ХХХХХ (5 цифр) - номер записи в ЕГРЮЛ
   * - Ч (1 цифра) - контрольная сумма.
   */
  fun randomOgrnLegal(regionCode: Int? = null): String {
    val regCode = regionCode ?: Random.nextInt(1, 100)
    require(regCode in 1..99) { "Код региона должен быть 1-99" }

    val sign = if (Random.nextBoolean()) "1" else "5" // 1 или 5
    val year = Random.nextInt(0, 100).paddedDigits(2) // 00-99
    val region = regCode.paddedDigits(2)
    val inspectCode = Random.nextInt(0, 100).paddedDigits(2)
    val number = Random.nextInt(0, 100000).paddedDigits(5)

    val base = "$sign$year$region$inspectCode$number"
    val checksum = (base.toBigInteger() % 11.toBigInteger()).toString().last()

    return base + checksum
  }

  /**
   * Генерирует ОГРНИП для ИП (15 цифр).
   *
   * Формат: 3ГГККХХХХХХХХХЧ.
   * - ГГ (2 цифры) - год регистрации
   * - КК (2 цифры) - код региона
   * - ХХХХХХХХХ (9 цифр) - номер записи
   * - Ч (1 цифра) - контрольная сумма (mod 13)
   */
  @Suppress("unused")
  fun randomOgrnIp(regionCode: Int? = null): String {
    // 1. Признак ИП (всегда 3)
    val type = "3"

    // 2. Год регистрации (00-99)
    val year = Random.nextInt(0, 100).paddedDigits(2)

    // 3. Код региона (01-99)
    val region = Random.nextInt(1, 100).paddedDigits(2)

    // 4. Номер записи (9 цифр)
    val number = Random.nextInt(0, 1_000_000_000).paddedDigits(9)

    // 5. Контрольная цифра (mod 13)
    val base = "$type$year$region$number" // 1 + 2 + 2 + 9 = 14 цифр
    val checksum = (base.toBigInteger() % 13.toBigInteger()).toString().last()

    // Собираем итоговый ОГРНИП (15 цифр)
    return "$type$year$region$number$checksum".also {
      require(it.length == 15) {
        "Некорректная длина: ${it.length}. Ожидается 15 цифр. Номер: $it"
      }
    }
  }
}
