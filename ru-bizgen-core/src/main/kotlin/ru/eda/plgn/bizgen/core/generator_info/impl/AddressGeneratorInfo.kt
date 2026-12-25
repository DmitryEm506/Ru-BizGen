package ru.eda.plgn.bizgen.core.generator_info.impl

import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorStrInfo
import ru.eda.plgn.bizgen.core.generator.impl.AddressGenerator

/**
 * Действие, которое использует [AddressGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
class AddressGeneratorInfo : GeneratorStrInfo(
  id = "Address_b35bf562-5761-4a5d-ab00-36afca192d7c",
  name = "Адрес (индекс, регион, город и тд)",
  generator = AddressGenerator(),
  category = GeneratorCategory.GEO,
  detailedDescription = "Синтетический адрес в одной строке Address(...). Названия записаны латиницей. " +
    "Поле fullAddress объединяет части адреса, этаж указан отдельно в поле floor.",
  example = "Address(zipCode=001234, region=REPUBLIC OF TATARSTAN, city=KAZAN, district=CENTRAL, street=MIRA, " +
    "houseNum=7, building=BLOCK A, floor=2, apartment=15, postOfficeBox=P.O. BOX 9, " +
    "fullAddress=001234, REPUBLIC OF TATARSTAN, KAZAN, CENTRAL DISTRICT, MIRA ST., BLD. 7, BLOCK A, APT. 15, P.O. BOX 9)",
)
