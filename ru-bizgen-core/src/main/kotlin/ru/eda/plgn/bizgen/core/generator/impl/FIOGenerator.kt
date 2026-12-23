package ru.eda.plgn.bizgen.core.generator.impl

import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator.GeneratorStr

/**
 * Генератор ФИО в полном формате (Фамилия Имя Отчество).
 *
 * @author Dmitry_Emelyanenko
 */
class FIOFullGenerator : GeneratorStr {
  override val uniqueDistance: Int = 120

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(data = FioFormat.FULL.generate())
}

/**
 * Генератор ФИО в сокращенном формате (Фамилия И. О.).
 *
 * @author Dmitry_Emelyanenko
 */
class FIOShortGenerator : GeneratorStr {
  override val uniqueDistance: Int = 30

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(data = FioFormat.SHORT.generate())
}

/**
 * Генератор ФИО в формате инициалов (И.О. Фамилия).
 *
 * @author Dmitry_Emelyanenko
 */
class FIOInitialsGenerator : GeneratorStr {
  override val uniqueDistance: Int = 30

  override fun generate(): GeneratorResult<String> = GeneratorResultWithEscape(data = FioFormat.INITIALS.generate())
}

/** Форматы ФИО с общим выбором владельца и отчества. */
internal enum class FioFormat {
  FULL, SHORT, INITIALS;

  fun generate(): String {
    val person = PersonNameDirectory.random()
    return format(person, patronymics(person.gender).random())
  }

  fun format(person: PersonName, patronymic: String): String {
    val surname = person.surname.ru
    val name = person.givenName.ru
    return when (this) {
      FULL -> "$surname $name $patronymic"
      SHORT -> "$surname ${name.first()}.${patronymic.first()}."
      INITIALS -> "${name.first()}.${patronymic.first()}. $surname"
    }
  }
}

private val malePatronymics = listOf(
  "Александрович", "Алексеевич", "Анатольевич", "Андреевич", "Антонович",
  "Аркадьевич", "Артемович", "Борисович", "Вадимович", "Валентинович",
  "Валериевич", "Васильевич", "Викторович", "Витальевич", "Владимирович",
  "Владиславович", "Вячеславович", "Геннадьевич", "Георгиевич", "Григорьевич",
  "Данилович", "Денисович", "Дмитриевич", "Евгеньевич", "Егорович",
  "Иванович", "Игоревич", "Ильич", "Кириллович", "Константинович",
)

private val femalePatronymics = listOf(
  "Александровна", "Алексеевна", "Анатольевна", "Андреевна", "Антоновна",
  "Аркадьевна", "Артемовна", "Борисовна", "Вадимовна", "Валентиновна",
  "Валерьевна", "Васильевна", "Викторовна", "Витальевна", "Владимировна",
  "Владиславовна", "Вячеславовна", "Геннадьевна", "Георгиевна", "Григорьевна",
  "Даниловна", "Денисовна", "Дмитриевна", "Евгеньевна", "Егоровна",
  "Ивановна", "Игоревна", "Ильинична", "Кирилловна", "Константиновна"
)

/** Отчества для выбранной группы владельца. */
internal fun patronymics(gender: Gender): List<String> = when (gender) {
  Gender.MALE -> malePatronymics
  Gender.FEMALE -> femalePatronymics
}
