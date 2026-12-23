package ru.eda.plgn.bizgen.core.generator.impl

/** Пол владельца и соответствующий ему маркер в MRZ. */
internal enum class Gender(val marker: Char) {
  MALE('M'), FEMALE('F')
}

/** Написание имени или фамилии в ФИО и машиночитаемой зоне. */
internal class NameSpelling(val ru: String, val latin: String)

/** Согласованные данные одного владельца для одного вызова генератора. */
internal class PersonName(val gender: Gender, val surname: NameSpelling, val givenName: NameSpelling)

/** Общий справочник имён и фамилий для ФИО и MRZ загранпаспорта РФ. */
internal object PersonNameDirectory {
  private val maleNames = listOf(
    NameSpelling("Александр", "ALEKSANDR"), NameSpelling("Дмитрий", "DMITRIY"),
    NameSpelling("Максим", "MAKSIM"), NameSpelling("Сергей", "SERGEY"),
    NameSpelling("Андрей", "ANDREY"), NameSpelling("Алексей", "ALEKSEY"),
    NameSpelling("Иван", "IVAN"), NameSpelling("Михаил", "MIKHAIL"),
    NameSpelling("Артем", "ARTEM"), NameSpelling("Илья", "ILYA"),
    NameSpelling("Кирилл", "KIRILL"), NameSpelling("Никита", "NIKITA"),
    NameSpelling("Егор", "EGOR"), NameSpelling("Павел", "PAVEL"),
    NameSpelling("Роман", "ROMAN"), NameSpelling("Владимир", "VLADIMIR"),
    NameSpelling("Константин", "KONSTANTIN"), NameSpelling("Тимур", "TIMUR"),
    NameSpelling("Олег", "OLEG"), NameSpelling("Юрий", "YURIY"),
    NameSpelling("Василий", "VASILIY"), NameSpelling("Виктор", "VIKTOR"),
    NameSpelling("Глеб", "GLEB"), NameSpelling("Даниил", "DANIIL"),
    NameSpelling("Евгений", "EVGENIY"), NameSpelling("Захар", "ZAKHAR"),
    NameSpelling("Лев", "LEV"), NameSpelling("Матвей", "MATVEY"),
    NameSpelling("Николай", "NIKOLAY"), NameSpelling("Петр", "PETR"),
    NameSpelling("Степан", "STEPAN"), NameSpelling("Федор", "FEDOR"),
    NameSpelling("Ярослав", "YAROSLAV"), NameSpelling("Борис", "BORIS"),
    NameSpelling("Григорий", "GRIGORIY"), NameSpelling("Денис", "DENIS"),
    NameSpelling("Игорь", "IGOR"), NameSpelling("Леонид", "LEONID"),
    NameSpelling("Станислав", "STANISLAV"), NameSpelling("Тарас", "TARAS"),
    NameSpelling("Арсений", "ARSENIY"), NameSpelling("Валентин", "VALENTIN"),
    NameSpelling("Георгий", "GEORGIY"), NameSpelling("Елисей", "ELISEY"),
    NameSpelling("Игнат", "IGNAT"), NameSpelling("Клим", "KLIM"),
    NameSpelling("Марк", "MARK"), NameSpelling("Назар", "NAZAR"),
    NameSpelling("Оскар", "OSKAR"), NameSpelling("Родион", "RODION"),
  )

  private val femaleNames = listOf(
    NameSpelling("Елена", "ELENA"), NameSpelling("Ольга", "OLGA"),
    NameSpelling("Наталья", "NATALYA"), NameSpelling("Анна", "ANNA"),
    NameSpelling("Мария", "MARIYA"), NameSpelling("Ирина", "IRINA"),
    NameSpelling("Екатерина", "EKATERINA"), NameSpelling("Светлана", "SVETLANA"),
    NameSpelling("Татьяна", "TATYANA"), NameSpelling("Юлия", "YULIYA"),
    NameSpelling("Александра", "ALEKSANDRA"), NameSpelling("Алина", "ALINA"),
    NameSpelling("Алиса", "ALISA"), NameSpelling("Анастасия", "ANASTASIYA"),
    NameSpelling("Валентина", "VALENTINA"), NameSpelling("Вера", "VERA"),
    NameSpelling("Виктория", "VIKTORIYA"), NameSpelling("Галина", "GALINA"),
    NameSpelling("Дарья", "DARYA"), NameSpelling("Диана", "DIANA"),
    NameSpelling("Евгения", "EVGENIYA"), NameSpelling("Елизавета", "ELIZAVETA"),
    NameSpelling("Жанна", "ZHANNA"), NameSpelling("Зоя", "ZOYA"),
    NameSpelling("Инна", "INNA"), NameSpelling("Кира", "KIRA"),
    NameSpelling("Ксения", "KSENIYA"), NameSpelling("Лариса", "LARISA"),
    NameSpelling("Лидия", "LIDIYA"), NameSpelling("Любовь", "LYUBOV"),
    NameSpelling("Людмила", "LYUDMILA"), NameSpelling("Маргарита", "MARGARITA"),
    NameSpelling("Марина", "MARINA"), NameSpelling("Милана", "MILANA"),
    NameSpelling("Надежда", "NADEZHDA"), NameSpelling("Нина", "NINA"),
    NameSpelling("Полина", "POLINA"), NameSpelling("Раиса", "RAISA"),
    NameSpelling("Регина", "REGINA"), NameSpelling("Римма", "RIMMA"),
    NameSpelling("Снежана", "SNEZHANA"), NameSpelling("София", "SOFIYA"),
    NameSpelling("Тамара", "TAMARA"), NameSpelling("Ульяна", "ULYANA"),
    NameSpelling("Элина", "ELINA"), NameSpelling("Эльвира", "ELVIRA"),
    NameSpelling("Юлиана", "YULIANA"), NameSpelling("Яна", "YANA"),
    NameSpelling("Варвара", "VARVARA"), NameSpelling("Вероника", "VERONIKA"),
  )

  private val maleSurnames = listOf(
    NameSpelling("Иванов", "IVANOV"), NameSpelling("Петров", "PETROV"),
    NameSpelling("Сидоров", "SIDOROV"), NameSpelling("Смирнов", "SMIRNOV"),
    NameSpelling("Кузнецов", "KUZNETSOV"), NameSpelling("Попов", "POPOV"),
    NameSpelling("Васильев", "VASILYEV"), NameSpelling("Павлов", "PAVLOV"),
    NameSpelling("Семенов", "SEMENOV"), NameSpelling("Голубев", "GOLUBEV"),
    NameSpelling("Виноградов", "VINOGRADOV"), NameSpelling("Богданов", "BOGDANOV"),
    NameSpelling("Воробьев", "VOROBYEV"), NameSpelling("Федоров", "FEDOROV"),
    NameSpelling("Михайлов", "MIKHAILOV"), NameSpelling("Беляев", "BELYAEV"),
    NameSpelling("Тарасов", "TARASOV"), NameSpelling("Белов", "BELOV"),
    NameSpelling("Комаров", "KOMAROV"), NameSpelling("Орлов", "ORLOV"),
    NameSpelling("Киселев", "KISELEV"), NameSpelling("Макаров", "MAKAROV"),
    NameSpelling("Андреев", "ANDREEV"), NameSpelling("Ковалев", "KOVALEV"),
    NameSpelling("Ильин", "ILIN"), NameSpelling("Гусев", "GUSEV"),
    NameSpelling("Титов", "TITOV"), NameSpelling("Кузьмин", "KUZMIN"),
    NameSpelling("Кудрявцев", "KUDRYAVTSEV"), NameSpelling("Баранов", "BARANOV"),
    NameSpelling("Куликов", "KULIKOV"), NameSpelling("Алексеев", "ALEKSEEV"),
    NameSpelling("Степанов", "STEPANOV"), NameSpelling("Яковлев", "YAKOVLEV"),
    NameSpelling("Сорокин", "SOROKIN"), NameSpelling("Сергеев", "SERGEEV"),
    NameSpelling("Романов", "ROMANOV"), NameSpelling("Захаров", "ZAKHAROV"),
    NameSpelling("Борисов", "BORISOV"), NameSpelling("Королев", "KOROLEV"),
    NameSpelling("Герасимов", "GERASIMOV"), NameSpelling("Пономарев", "PONOMAREV"),
    NameSpelling("Григорьев", "GRIGORYEV"), NameSpelling("Лазарев", "LAZAREV"),
    NameSpelling("Медведев", "MEDVEDEV"), NameSpelling("Ершов", "ERSHOV"),
    NameSpelling("Никитин", "NIKITIN"), NameSpelling("Соболев", "SOBOLEV"),
    NameSpelling("Рябов", "RYABOV"), NameSpelling("Поляков", "POLYAKOV"),
    NameSpelling("Цветков", "TSVETKOV"), NameSpelling("Жуков", "ZHUKOV"),
    NameSpelling("Коновалов", "KONOVALOV"), NameSpelling("Крылов", "KRYLOV"),
    NameSpelling("Скворцов", "SKVORTSOV"), NameSpelling("Зайцев", "ZAYTSEV"),
    NameSpelling("Ермаков", "ERMAKOV"), NameSpelling("Фролов", "FROLOV"),
    NameSpelling("Данилов", "DANILOV"), NameSpelling("Мельников", "MELNIKOV"),
  )

  // В этом наборе все фамилии оканчиваются на «ов», «ев» или «ин».
  private val femaleSurnames = maleSurnames.map { NameSpelling(it.ru + "а", it.latin + "A") }

  fun random(): PersonName = select(Gender.entries.random(), maleSurnames.indices.random(), maleNames.indices.random())

  fun select(gender: Gender, surnameIndex: Int, nameIndex: Int): PersonName = when (gender) {
    Gender.MALE -> PersonName(gender, maleSurnames[surnameIndex], maleNames[nameIndex])
    Gender.FEMALE -> PersonName(gender, femaleSurnames[surnameIndex], femaleNames[nameIndex])
  }
}
