package ru.eda.plgn.bizgen.core.generator.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.eda.plgn.bizgen.core.fixture.ExpectedNames

/** Перебирает записи тем же способом, что и случайный выбор в ядре. */
internal fun allPeople(gender: Gender): Sequence<PersonName> = sequence {
  for (surname in 0 until 60) {
    for (name in 0 until 50) yield(PersonNameDirectory.select(gender, surname, name))
  }
}

/** Сверка полного состава с согласованными написаниями. */
internal class PersonNameDirectoryTest {
  @Test
  @DisplayName("Все сочетания доступны в обоих алфавитах")
  fun allSpellings() {
    val russian = mutableSetOf<String>()
    val latin = mutableSetOf<String>()
    for (gender in Gender.entries) {
      val names = ExpectedNames.givenNames(gender.marker)
      val surnames = ExpectedNames.surnames(gender.marker)
      assertEquals(50, names.size)
      assertEquals(60, surnames.size)
      val ending = if (gender == Gender.MALE) Regex(".+(ов|ев|ин)") else Regex(".+(ова|ева|ина)")
      assertTrue(surnames.keys.all { it.matches(ending) })
      val ru = Regex("[А-ЯЁ][а-яё]+")
      val en = Regex("[A-Z]+")
      for ((key, value) in names.entries + surnames.entries) {
        assertTrue(key.matches(ru), key)
        assertTrue(value.matches(en), value)
      }
      for (person in allPeople(gender)) {
        assertEquals(gender, person.gender)
        assertEquals(names[person.givenName.ru], person.givenName.latin)
        assertEquals(surnames[person.surname.ru], person.surname.latin)
        russian.add("${person.surname.ru} ${person.givenName.ru}")
        latin.add("${person.surname.latin} ${person.givenName.latin}")
      }
    }
    assertEquals(6000, russian.size)
    assertEquals(6000, latin.size)
  }
}
