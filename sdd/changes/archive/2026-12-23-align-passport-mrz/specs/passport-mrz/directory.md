# Согласованный состав общего справочника ФИО и MRZ

ФИО использует кириллицу, MRZ использует латиницу из той же записи. Сохранены все имена и фамилии [генератора ФИО на ревизии 681e745](https://github.com/DmitryEm506/Ru-BizGen/blob/681e7454c109428bd968d99848dc39111e81d412/ru-bizgen-core/src/main/kotlin/ru/eda/plgn/bizgen/core/generator/impl/FIOGenerator.kt#L46-L73) и все 20 имён и 25 фамилий прежнего набора MRZ.

## Имена

Столбцы для `M` и `F` независимы. Каждое имя сочетается с любой фамилией той же группы.

| Имя | M | Имя | F |
|---|---|---|---|
| Александр | ALEKSANDR | Елена | ELENA |
| Дмитрий | DMITRIY | Ольга | OLGA |
| Максим | MAKSIM | Наталья | NATALYA |
| Сергей | SERGEY | Анна | ANNA |
| Андрей | ANDREY | Мария | MARIYA |
| Алексей | ALEKSEY | Ирина | IRINA |
| Иван | IVAN | Екатерина | EKATERINA |
| Михаил | MIKHAIL | Светлана | SVETLANA |
| Артем | ARTEM | Татьяна | TATYANA |
| Илья | ILYA | Юлия | YULIYA |
| Кирилл | KIRILL | Александра | ALEKSANDRA |
| Никита | NIKITA | Алина | ALINA |
| Егор | EGOR | Алиса | ALISA |
| Павел | PAVEL | Анастасия | ANASTASIYA |
| Роман | ROMAN | Валентина | VALENTINA |
| Владимир | VLADIMIR | Вера | VERA |
| Константин | KONSTANTIN | Виктория | VIKTORIYA |
| Тимур | TIMUR | Галина | GALINA |
| Олег | OLEG | Дарья | DARYA |
| Юрий | YURIY | Диана | DIANA |
| Василий | VASILIY | Евгения | EVGENIYA |
| Виктор | VIKTOR | Елизавета | ELIZAVETA |
| Глеб | GLEB | Жанна | ZHANNA |
| Даниил | DANIIL | Зоя | ZOYA |
| Евгений | EVGENIY | Инна | INNA |
| Захар | ZAKHAR | Кира | KIRA |
| Лев | LEV | Ксения | KSENIYA |
| Матвей | MATVEY | Лариса | LARISA |
| Николай | NIKOLAY | Лидия | LIDIYA |
| Петр | PETR | Любовь | LYUBOV |
| Степан | STEPAN | Людмила | LYUDMILA |
| Федор | FEDOR | Маргарита | MARGARITA |
| Ярослав | YAROSLAV | Марина | MARINA |
| Борис | BORIS | Милана | MILANA |
| Григорий | GRIGORIY | Надежда | NADEZHDA |
| Денис | DENIS | Нина | NINA |
| Игорь | IGOR | Полина | POLINA |
| Леонид | LEONID | Раиса | RAISA |
| Станислав | STANISLAV | Регина | REGINA |
| Тарас | TARAS | Римма | RIMMA |
| Арсений | ARSENIY | Снежана | SNEZHANA |
| Валентин | VALENTIN | София | SOFIYA |
| Георгий | GEORGIY | Тамара | TAMARA |
| Елисей | ELISEY | Ульяна | ULYANA |
| Игнат | IGNAT | Элина | ELINA |
| Клим | KLIM | Эльвира | ELVIRA |
| Марк | MARK | Юлиана | YULIANA |
| Назар | NAZAR | Яна | YANA |
| Оскар | OSKAR | Варвара | VARVARA |
| Родион | RODION | Вероника | VERONIKA |

## Фамилии

На ревизии `681e745` последние десять фамилий, начиная с Цветковой, встречались в ФИО только в женской форме. Теперь обе формы входят в согласованный набор для ФИО и MRZ.

| Фамилия | M | Фамилия | F |
|---|---|---|---|
| Иванов | IVANOV | Иванова | IVANOVA |
| Петров | PETROV | Петрова | PETROVA |
| Сидоров | SIDOROV | Сидорова | SIDOROVA |
| Смирнов | SMIRNOV | Смирнова | SMIRNOVA |
| Кузнецов | KUZNETSOV | Кузнецова | KUZNETSOVA |
| Попов | POPOV | Попова | POPOVA |
| Васильев | VASILYEV | Васильева | VASILYEVA |
| Павлов | PAVLOV | Павлова | PAVLOVA |
| Семенов | SEMENOV | Семенова | SEMENOVA |
| Голубев | GOLUBEV | Голубева | GOLUBEVA |
| Виноградов | VINOGRADOV | Виноградова | VINOGRADOVA |
| Богданов | BOGDANOV | Богданова | BOGDANOVA |
| Воробьев | VOROBYEV | Воробьева | VOROBYEVA |
| Федоров | FEDOROV | Федорова | FEDOROVA |
| Михайлов | MIKHAILOV | Михайлова | MIKHAILOVA |
| Беляев | BELYAEV | Беляева | BELYAEVA |
| Тарасов | TARASOV | Тарасова | TARASOVA |
| Белов | BELOV | Белова | BELOVA |
| Комаров | KOMAROV | Комарова | KOMAROVA |
| Орлов | ORLOV | Орлова | ORLOVA |
| Киселев | KISELEV | Киселева | KISELEVA |
| Макаров | MAKAROV | Макарова | MAKAROVA |
| Андреев | ANDREEV | Андреева | ANDREEVA |
| Ковалев | KOVALEV | Ковалева | KOVALEVA |
| Ильин | ILIN | Ильина | ILINA |
| Гусев | GUSEV | Гусева | GUSEVA |
| Титов | TITOV | Титова | TITOVA |
| Кузьмин | KUZMIN | Кузьмина | KUZMINA |
| Кудрявцев | KUDRYAVTSEV | Кудрявцева | KUDRYAVTSEVA |
| Баранов | BARANOV | Баранова | BARANOVA |
| Куликов | KULIKOV | Куликова | KULIKOVA |
| Алексеев | ALEKSEEV | Алексеева | ALEKSEEVA |
| Степанов | STEPANOV | Степанова | STEPANOVA |
| Яковлев | YAKOVLEV | Яковлева | YAKOVLEVA |
| Сорокин | SOROKIN | Сорокина | SOROKINA |
| Сергеев | SERGEEV | Сергеева | SERGEEVA |
| Романов | ROMANOV | Романова | ROMANOVA |
| Захаров | ZAKHAROV | Захарова | ZAKHAROVA |
| Борисов | BORISOV | Борисова | BORISOVA |
| Королев | KOROLEV | Королева | KOROLEVA |
| Герасимов | GERASIMOV | Герасимова | GERASIMOVA |
| Пономарев | PONOMAREV | Пономарева | PONOMAREVA |
| Григорьев | GRIGORYEV | Григорьева | GRIGORYEVA |
| Лазарев | LAZAREV | Лазарева | LAZAREVA |
| Медведев | MEDVEDEV | Медведева | MEDVEDEVA |
| Ершов | ERSHOV | Ершова | ERSHOVA |
| Никитин | NIKITIN | Никитина | NIKITINA |
| Соболев | SOBOLEV | Соболева | SOBOLEVA |
| Рябов | RYABOV | Рябова | RYABOVA |
| Поляков | POLYAKOV | Полякова | POLYAKOVA |
| Цветков | TSVETKOV | Цветкова | TSVETKOVA |
| Жуков | ZHUKOV | Жукова | ZHUKOVA |
| Коновалов | KONOVALOV | Коновалова | KONOVALOVA |
| Крылов | KRYLOV | Крылова | KRYLOVA |
| Скворцов | SKVORTSOV | Скворцова | SKVORTSOVA |
| Зайцев | ZAYTSEV | Зайцева | ZAYTSEVA |
| Ермаков | ERMAKOV | Ермакова | ERMAKOVA |
| Фролов | FROLOV | Фролова | FROLOVA |
| Данилов | DANILOV | Данилова | DANILOVA |
| Мельников | MELNIKOV | Мельникова | MELNIKOVA |
