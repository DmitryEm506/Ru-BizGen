package ru.eda.plgn.bizgen.core.generator_info.impl.iban

import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorStrInfo
import ru.eda.plgn.bizgen.core.generator.impl.IbanRuGenerator

/**
 * Действие, которое использует [IbanRuGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
class IbanRuGeneratorInfo : GeneratorStrInfo(
  id = "IbanRu_13cbe98c-fc00-4a93-8be9-8cfc00ca93d2",
  name = "IBAN RU (33)",
  generator = IbanRuGenerator(),
  category = GeneratorCategory.BANKING,
  detailedDescription = "Российский IBAN (33 символа). После RU и двух контрольных цифр (mod 97) идут 9 цифр БИК " +
    "и 20 цифр счёта. Корреспондентский счёт сформирован для того же БИК.",
  example = "RU9304452522530101810500000007225",
)
