package ru.eda.plgn.bizgen.core.generator_info.impl.passport

import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorStrInfo
import ru.eda.plgn.bizgen.core.generator.impl.ForeignPassportRuMrzGenerator

/**
 * Действие, которое использует [ForeignPassportRuMrzGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
class ForeignPassportRuMrzGeneratorInfo : GeneratorStrInfo(
  id = "ForeignPassportRuMrz_d4e5f6a7-b8c9-4d0e-1f2a-3b4c5d6e7f8a",
  name = "Загранпаспорт РФ (MRZ)",
  generator = ForeignPassportRuMrzGenerator(),
  category = GeneratorCategory.PERSONAL,
  detailedDescription = "MRZ загранпаспорта РФ (TD-3), 88 символов. Две части по 44 символа соединены без разделителя. " +
    "Имя и форма фамилии согласованы с полом владельца.",
  example = "P<RUSFEDOROVA<<MARIYA<<<<<<<<<<<<<<<<<<<<<<<7155076676RUS0307226F33072502208502684946444",
)
