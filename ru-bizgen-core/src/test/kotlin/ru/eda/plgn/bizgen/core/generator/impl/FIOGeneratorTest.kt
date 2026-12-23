package ru.eda.plgn.bizgen.core.generator.impl

import io.kotest.matchers.string.shouldMatch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import ru.eda.plgn.bizgen.core.fixture.ExpectedNames
import ru.eda.plgn.bizgen.core.generator.GeneratorStrTest
import ru.eda.plgn.bizgen.core.generator_info.GeneratorStrInfo
import ru.eda.plgn.bizgen.core.generator_info.impl.fio.FIOFullGeneratorInfo
import ru.eda.plgn.bizgen.core.generator_info.impl.fio.FIOInitialsGeneratorInfo
import ru.eda.plgn.bizgen.core.generator_info.impl.fio.FIOShortGeneratorInfo

/**
 * Тесты для генератора полного ФИО - [FIOFullGenerator].
 *
 * @author Dmitry_Emelyanenko
 */
internal class FIOGeneratorTest {

  @Test
  @DisplayName("Сохранены все мужские и женские отчества из исходного справочника")
  fun originalPatronymics() {
    // Эталон из FIOGenerator.kt на ревизии 681e745. Порядок выбора значения не имеет.
    val male = listOf(
      "Александрович", "Алексеевич", "Анатольевич", "Андреевич", "Антонович",
      "Аркадьевич", "Артемович", "Борисович", "Вадимович", "Валентинович",
      "Валериевич", "Васильевич", "Викторович", "Витальевич", "Владимирович",
      "Владиславович", "Вячеславович", "Геннадьевич", "Георгиевич", "Григорьевич",
      "Данилович", "Денисович", "Дмитриевич", "Евгеньевич", "Егорович",
      "Иванович", "Игоревич", "Ильич", "Кириллович", "Константинович",
    )
    val female = listOf(
      "Александровна", "Алексеевна", "Анатольевна", "Андреевна", "Антоновна",
      "Аркадьевна", "Артемовна", "Борисовна", "Вадимовна", "Валентиновна",
      "Валерьевна", "Васильевна", "Викторовна", "Витальевна", "Владимировна",
      "Владиславовна", "Вячеславовна", "Геннадьевна", "Георгиевна", "Григорьевна",
      "Даниловна", "Денисовна", "Дмитриевна", "Евгеньевна", "Егоровна",
      "Ивановна", "Игоревна", "Ильинична", "Кирилловна", "Константиновна",
    )
    assertEquals(male.sorted(), patronymics(Gender.MALE).sorted())
    assertEquals(female.sorted(), patronymics(Gender.FEMALE).sorted())
  }

  @Test
  @DisplayName("Все фамилии доступны в каждом формате")
  fun allSurnames() {
    val additions = setOf(
      "Цветков", "Жуков", "Коновалов", "Крылов", "Скворцов",
      "Зайцев", "Ермаков", "Фролов", "Данилов", "Мельников",
    )
    for (gender in Gender.entries) {
      val expected = ExpectedNames.surnames(gender.marker).keys
      for (format in FioFormat.entries) {
        val actual = allPeople(gender).map { person ->
          val fio = format.format(person, patronymics(gender).first())
          if (format == FioFormat.INITIALS) fio.substringAfter(' ') else fio.substringBefore(' ')
        }.toSet()
        assertEquals(expected, actual)
        if (gender == Gender.MALE) {
          assertTrue(actual.containsAll(additions))
          assertEquals(50, (actual - additions).size)
        }
      }
    }
  }

  @Test
  @DisplayName("Мужское ФИО во всех форматах")
  fun maleFormats() {
    val person = allPeople(Gender.MALE).single { it.surname.ru == "Цветков" && it.givenName.ru == "Кирилл" }
    assertFormats(person, "Иванович", "ич", "Цветков Кирилл Иванович", "Цветков К.И.", "К.И. Цветков")
  }

  @Test
  @DisplayName("Женское ФИО во всех форматах")
  fun femaleFormats() {
    val person = allPeople(Gender.FEMALE).single { it.surname.ru == "Цветкова" && it.givenName.ru == "Алина" }
    assertFormats(person, "Ивановна", "на", "Цветкова Алина Ивановна", "Цветкова А.И.", "А.И. Цветкова")
  }

  private fun assertFormats(person: PersonName, middle: String, ending: String, full: String, short: String, initials: String) {
    val group = patronymics(person.gender)
    assertEquals(30, group.toSet().size)
    assertTrue(group.all { it.endsWith(ending) })
    assertTrue(middle in group)
    assertEquals(full, FioFormat.FULL.format(person, middle))
    assertEquals(short, FioFormat.SHORT.format(person, middle))
    assertEquals(initials, FioFormat.INITIALS.format(person, middle))
  }

  @Test
  @DisplayName("Число разных строк с учётом совпадающих инициалов и выдача генераторов")
  fun distinctValues() {
    assertValues(FioFormat.FULL, FIOFullGeneratorInfo(), 180_000, 120)
    assertValues(FioFormat.SHORT, FIOShortGeneratorInfo(), 19_680, 30)
    assertValues(FioFormat.INITIALS, FIOInitialsGeneratorInfo(), 19_680, 30)
  }

  private fun assertValues(format: FioFormat, info: GeneratorStrInfo, count: Int, distance: Int) {
    val values = mutableSetOf<String>()
    for (gender in Gender.entries) {
      for (person in allPeople(gender)) {
        for (middle in patronymics(gender)) {
          values.add(format.format(person, middle))
        }
      }
    }
    assertEquals(count, values.size)
    assertTrue(info.example in values, info.example)
    val generator = info.generator
    assertEquals(distance, generator.uniqueDistance)
    repeat(generator.uniqueDistance) {
      val result = generator.generate()
      assertTrue(result.toClipboard in values, result.toClipboard)
      assertEquals("\"${result.toClipboard}\"", result.toEditor)
    }
  }

  @Nested
  @DisplayName("Testing scope: FIOFullGenerator")
  inner class FIOFullGeneratorCases : GeneratorStrTest(FIOFullGenerator()) {

    @TestFactory
    internal fun `Should generate a full name in format 'Lastname Firstname Patronymic'`() =
      testsOnDistanceToClipboard { fio ->
        fio shouldMatch Regex("""^[А-ЯЁ][а-яё]+ [А-ЯЁ][а-яё]+ [А-ЯЁ][а-яё]+$""")
      }

    @Test
    internal fun `Should return an editor-escaped full name`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("""^"[А-ЯЁ][а-яё]+ [А-ЯЁ][а-яё]+ [А-ЯЁ][а-яё]+"$""")
    }
  }

  @Nested
  @DisplayName("Testing scope: FIOShortGenerator")
  inner class FIOShortGeneratorCases : GeneratorStrTest(FIOShortGenerator()) {

    @TestFactory
    internal fun `Should generate a short name in format 'Lastname IO'`() =
      testsOnDistanceToClipboard { fio ->
        fio shouldMatch Regex("""^[А-ЯЁ][а-яё]+ [А-ЯЁ]\.[А-ЯЁ]\.$""")
      }

    @Test
    internal fun `Should return an editor-escaped short name`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("""^"[А-ЯЁ][а-яё]+ [А-ЯЁ]\.[А-ЯЁ]\."$""")
    }
  }

  @Nested
  @DisplayName("Testing scope: FIOInitialsGenerator")
  inner class FIOInitialsGeneratorCases : GeneratorStrTest(FIOInitialsGenerator()) {

    @TestFactory
    internal fun `Should generate initials name in format IO Lastname`() =
      testsOnDistanceToClipboard { fio ->
        fio shouldMatch Regex("""^[А-ЯЁ]\.[А-ЯЁ]\. [А-ЯЁ][а-яё]+$""")
      }

    @Test
    internal fun `Should return an editor-escaped initials name`() {
      val result = generator.generate()
      result.toEditor shouldMatch Regex("""^"[А-ЯЁ]\.[А-ЯЁ]\. [А-ЯЁ][а-яё]+"$""")
    }
  }
}
