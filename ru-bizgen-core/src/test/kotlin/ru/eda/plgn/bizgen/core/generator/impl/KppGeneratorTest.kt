package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.ints.shouldBeInRange
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.TestFactory
import ru.eda.plgn.bizgen.core.fixture.assertValidKpp
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest

/**
 * Тесты для генератора КПП — [KppGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class KppGeneratorTest : GeneratorStrTest(KppGenerator()) {

  @TestFactory
  @DisplayName("КПП состоит из девяти цифр")
  fun kppFormat() = testsOnDistanceToClipboard(test = ::assertValidKpp)

  @TestFactory
  internal fun `Should generate a KPP with valid reason code (01-50)`() = testsOnDistanceToClipboard { kpp ->
    val reasonCode = kpp.substring(4, 6).toInt()
    reasonCode shouldBeInRange 1..50
  }
}
