package ru.eda.plgn.bizgen.core.generator_info.impl

import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorStrInfo
import ru.eda.plgn.bizgen.core.generator.impl.CountryGenerator

/**
 * Действие, которое использует [CountryGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
class CountryGeneratorInfo : GeneratorStrInfo(
  id = "Country_d993c531-359d-476e-a1cb-098cc945ea99",
  name = "Страна (код, название рус+англ, alpha2, alpha3)",
  generator = CountryGenerator(),
  category = GeneratorCategory.GEO,
  detailedDescription = "Страна из встроенного справочника. Строка Country(...) содержит поля code, alpha2Code, alpha3Code, name, engName " +
    "в указанном порядке. Цифровой код сохраняет ведущие нули. Названия даны на русском и английском языках.",
  example = "Country(code=643, alpha2Code=RU, alpha3Code=RUS, name=РОССИЯ, engName=RUSSIA)",
)
