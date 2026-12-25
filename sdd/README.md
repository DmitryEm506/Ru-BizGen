# Ru BizGen · план по итогам аудита

Аудит от 19.12.2026 охватывает [ревизию d0fc370](https://github.com/DmitryEm506/Ru-BizGen/tree/d0fc370f516ecc244ff9e44ddad2e8ceca326878), версию 1.12.261. План начат 20.12.2026. Номера в столбце «Аудит» соответствуют разделам исходного отчёта. Для работы с планом локальные файлы из `out/` не нужны.

**01 · [PR #141](https://github.com/DmitryEm506/Ru-BizGen/pull/141) включён в `dev`.** Российский IBAN сохраняет полный БИК и счёт. Корреспондентский счёт проходит проверку ключа и совпадает с БИК по последним трём цифрам. Дистанция 130 подтверждена для обоих генераторов. Проверка на стенде не проводилась.

[Действующие требования](specs/russian-bank-details/spec.md) · [Решение](changes/archive/2026-12-20-correct-russian-bank-details/design.md) · [Схема](changes/archive/2026-12-20-correct-russian-bank-details/infographic.md) · [Задачи](changes/archive/2026-12-20-correct-russian-bank-details/tasks.md) · [Ревью](changes/archive/2026-12-20-correct-russian-bank-details/review.md)

**02 · [PR #142](https://github.com/DmitryEm506/Ru-BizGen/pull/142) включён в `dev`.** MCP проверяет точное значение `count` и выдаёт пакеты до 1000 значений с учётом размеров справочников. Все четыре файла [навыка установки](../skills/setup-ru-bizgen-mcp/SKILL.md) доступны по публичной ссылке из `dev` и сверены с ревизией `4ad34f5`. Полный запуск из стороннего проекта по ссылке на `dev` и вызов из подключённого клиента не подтверждены.

[Пакеты](specs/mcp-batches/spec.md) · [Установка](specs/mcp-setup/spec.md) · [Решение](changes/archive/2026-12-20-validate-mcp-batches/design.md) · [Схема](changes/archive/2026-12-20-validate-mcp-batches/infographic.md) · [Задачи](changes/archive/2026-12-20-validate-mcp-batches/tasks.md) · [Ревью](changes/archive/2026-12-20-validate-mcp-batches/review.md)

**03 · [PR #143](https://github.com/DmitryEm506/Ru-BizGen/pull/143) включён в `dev`.** Docker и Compose публикуют порт в локальных примерах на `127.0.0.1`. Для доступа из сети нужно явно задать `MCP_BIND_ADDRESS` и ограничить круг клиентов. До слияния HTTP и MCP проверены через 19081. После пересоздания контейнера из `9a13f82` подтверждены привязка к `127.0.0.1:8081`, UID и GID JVM 10001, успешный healthcheck и три разных UUID через Codex.

[Установка и запуск](specs/mcp-setup/spec.md) · [Решение](changes/archive/2026-12-20-restrict-local-mcp/design.md) · [Схема](changes/archive/2026-12-20-restrict-local-mcp/infographic.md) · [Задачи](changes/archive/2026-12-20-restrict-local-mcp/tasks.md) · [Ревью](changes/archive/2026-12-20-restrict-local-mcp/review.md)

**04 · [Стабилизация быстрых тестов генераторов](changes/archive/2026-12-20-stabilize-generator-tests/proposal.md).** Реализация и ревью завершены. Повтор допустимого значения больше не вызывает случайного отказа в быстром наборе. Все 17 классов `*DUTest`, их группы и поиск максимальной дистанции сохранены. Локально прошли 7 470 быстрых тестов и четыре проверки `PhoneNumberRuDUTest`. Остальные тяжёлые группы повторно не запускались.

[Действующие требования](specs/generator-tests/spec.md) · [Решение](changes/archive/2026-12-20-stabilize-generator-tests/design.md) · [Схема](changes/archive/2026-12-20-stabilize-generator-tests/infographic.md) · [Задачи](changes/archive/2026-12-20-stabilize-generator-tests/tasks.md) · [Ревью](changes/archive/2026-12-20-stabilize-generator-tests/review.md)

**05 · [Восстановление отчёта JMH](changes/archive/2026-12-20-restore-jmh-report/proposal.md).** Реализация и ревью завершены. В коротких прогонах JMH 1.36 и 1.37 отчёт сохранил результаты всех 31 генератора. Для JSON 1.37 файлы Windows и Linux совпали побайтово. Gradle проверен на Windows. После архивации [таблица в README](../README.md#-отчет-производительности) обновлена по полному прогону JMH 1.37 от 20.12.2026 с 620 измерениями.

[Действующие требования](specs/jmh-report/spec.md) · [Решение](changes/archive/2026-12-20-restore-jmh-report/design.md) · [Схема](changes/archive/2026-12-20-restore-jmh-report/infographic.md) · [Задачи](changes/archive/2026-12-20-restore-jmh-report/tasks.md) · [Ревью](changes/archive/2026-12-20-restore-jmh-report/review.md)

**06 · [Публикация сводного отчёта Kover](changes/archive/2026-12-20-publish-kover-report/proposal.md).** Реализация и [ревью](changes/archive/2026-12-20-publish-kover-report/review.md) завершены. Сводный HTML включает ядро, плагин и MCP. После 54 тестов дистанций повторно прошли 7 477 быстрых тестов. Все 112 показателей на сводной странице совпали с отдельным быстрым прогоном. В локальном ZIP проверены 442 файла и 5 748 внутренних ссылок. Копия для Dokka совпала с содержимым архива.

[Действующие требования](specs/kover-report/spec.md) · [Задачи](changes/archive/2026-12-20-publish-kover-report/tasks.md)

[PR #146](https://github.com/DmitryEm506/Ru-BizGen/pull/146) включён в `dev`. [Архив из CI Dev](https://github.com/DmitryEm506/Ru-BizGen/actions/runs/50667983470/artifacts/17383186727) прошёл [приёмку](specs/kover-report/spec.md#scenario-чистая-рабочая-директория). Размер и SHA-256 совпали с данными GitHub. Проверены 442 файла, 5 748 внутренних ссылок и доступность страниц классов всех трёх модулей.

**07 · [Цифры в машинных полях](changes/archive/2026-12-21-normalize-machine-digits/proposal.md).** Реализация и [ревью](changes/archive/2026-12-21-normalize-machine-digits/review.md) завершены. До исправления на `ar-EG` падали проверки 11 типов из 13. Теперь все 13 типов и ведущие нули проходят проверку в отдельных JVM для `ru-RU` и `ar-EG`. В `check` входят задачи `:ru-bizgen-core:machineDigitsRUTest` и `:ru-bizgen-core:machineDigitsEGTest`. Локально прошли 54 теста дистанций и 7 505 быстрых тестов.

[Действующие требования](specs/machine-digits/spec.md) · [Задачи](changes/archive/2026-12-21-normalize-machine-digits/tasks.md)

[PR #147](https://github.com/DmitryEm506/Ru-BizGen/pull/147) включён в `dev` на ревизии `410cdbe`.

**08 · [Предпросмотр вставки в редактор](changes/archive/2026-12-22-align-editor-preview/proposal.md).** Реализация и [ревью](changes/archive/2026-12-22-align-editor-preview/review.md) завершены. Для UUID, адреса и страны текст и длина примера совпали со вставкой во всех трёх режимах обрамления. При смене обрамления пример сохраняется. Формат вставки не изменился. Локально прошли 7 516 быстрых тестов и три сценария Driver без пропусков. Описание проверено в собранном ZIP плагина.

[Действующие требования](specs/editor-preview/spec.md) · [Задачи](changes/archive/2026-12-22-align-editor-preview/tasks.md)

[PR #149](https://github.com/DmitryEm506/Ru-BizGen/pull/149) включён в `dev` на ревизии `ac5fd04`.

**09 · [Замена выделения в редакторе](changes/archive/2026-12-22-replace-editor-selection/proposal.md).** Реализация и [ревью](changes/archive/2026-12-22-replace-editor-selection/review.md) завершены. Замечание по имени Driver-теста исправлено и проверено адресным запуском. Один вызов вставляет одинаковое значение во все позиции и заменяет выделенные фрагменты. Один Undo возвращает исходный текст. Буфер обновляется только после успешной вставки при включённом копировании. Локально прошли 7 531 быстрый тест и пять сценариев Driver без пропусков. Без выбора генератора тест отключённого копирования падает на ожидании UUID.

[Действующие требования](specs/editor-insertion/spec.md) · [Решение](changes/archive/2026-12-22-replace-editor-selection/design.md) · [Схема](changes/archive/2026-12-22-replace-editor-selection/infographic.md) · [Задачи](changes/archive/2026-12-22-replace-editor-selection/tasks.md)

[PR #150](https://github.com/DmitryEm506/Ru-BizGen/pull/150) включён в `dev` на ревизии `83be1c5`.

**10 · [Проверка справочника ОКТМО](changes/archive/2026-12-22-verify-oktmo-directory/proposal.md).** Реализация и локальная приёмка завершены. [Ревью](changes/archive/2026-12-22-verify-oktmo-directory/review.md) пройдено с первого раунда без замечаний. Встроены 1 232 кода городов из раздела 2 ОКТМО Росстата от 01.10.2026. Все 1 128 разных префиксов проверены по разделу 1. Остальные населённые пункты в выборку не входят. Срез не обновляется автоматически.

Оба генератора объявляют дистанцию 10. В адресном и полном прогонах поиск показал 11 для обеих длин. Через HTTP получено по 1 000 разных кодов каждого типа, на 1 001 получена ошибка диапазона. В ZIP плагина и дистрибутиве MCP проверено совпадение встроенного файла с эталоном. Прошли 54 статистические и 7 557 быстрых проверок без пропусков.

[Решение](changes/archive/2026-12-22-verify-oktmo-directory/design.md) · [Схема](changes/archive/2026-12-22-verify-oktmo-directory/infographic.md) · [Задачи](changes/archive/2026-12-22-verify-oktmo-directory/tasks.md)

[Состав справочников](specs/oktmo-directory/spec.md) · [Проверка дистанции](specs/generator-tests/spec.md) · [Пакеты MCP](specs/mcp-batches/spec.md)

[PR #151](https://github.com/DmitryEm506/Ru-BizGen/pull/151) включён в `dev` на ревизии `681e745`.

**11 · [Общий справочник ФИО и MRZ](changes/archive/2026-12-23-align-passport-mrz/proposal.md).** Изменение архивировано 23.12.2026. [Ревью](changes/archive/2026-12-23-align-passport-mrz/review.md) пройдено во втором раунде после добавления независимой проверки всех 60 отчеств. Три формата ФИО и MRZ используют [100 имён и 60 пар фамилий](changes/archive/2026-12-23-align-passport-mrz/specs/passport-mrz/directory.md). Перебор подтвердил 180 000 полных ФИО, по 19 680 строк в сокращённых форматах и 6 000 разных первых частей MRZ. Маркер пола согласован с именем и формой фамилии. Исправлены описание и пример в MCP.

Прошли 54 статистические и 7 568 быстрых проверок без ошибок и пропусков, включая обе локали и реальный HTTP. Для полного ФИО поиск дошёл до границы 130 при минимуме 120, для обоих сокращённых форматов показал 33 при минимуме 30. Дистанция MRZ 130 сохранена, отдельного статистического теста для неё нет. Вызовы генераторов независимы.

[Требования к ФИО](specs/personal-names/spec.md) · [Требования к MRZ](specs/passport-mrz/spec.md) · [Решение](changes/archive/2026-12-23-align-passport-mrz/design.md) · [Схема](changes/archive/2026-12-23-align-passport-mrz/infographic.md) · [Задачи](changes/archive/2026-12-23-align-passport-mrz/tasks.md)

[PR #152](https://github.com/DmitryEm506/Ru-BizGen/pull/152) включён в `dev` на ревизии `82b0ee0`.

**12 · [Описания и примеры генераторов](changes/archive/2026-12-23-clarify-generator-contracts/proposal.md).** Изменение архивировано 23.12.2026. [Ревью](changes/archive/2026-12-23-clarify-generator-contracts/review.md) пройдено с первого раунда без замечаний. До исправления упали 8 из 1 443 адресных проверок на двух примерах геоданных и шести описаниях. После исправления все 1 443 прошли. Формат строк, имена, идентификаторы и ключи типов сохранены. Подсказки MCP, README, карточка плагина и обе версии политики конфиденциальности различают справочные и синтетические данные.

В `check` прошли 7 582 проверки без ошибок и пропусков, включая обе локали и 12 тестов `McpHttpTest`. По HTTP проверены семь типов, полные пакеты из 246 стран и 100 кодов SWIFT-8. В ZIP от `buildPlugin` описание из `META-INF/plugin.xml` совпало с исходным HTML после удаления краевых пробелов и переводов строк. Алгоритмы генерации и UI не менялись, статистические и Driver-тесты не запускались. Актуальность банковских кодов и наличие филиалов не проверяются.

[Действующие требования](specs/generator-contracts/spec.md) · [Решение](changes/archive/2026-12-23-clarify-generator-contracts/design.md) · [Схема](changes/archive/2026-12-23-clarify-generator-contracts/infographic.md) · [Задачи](changes/archive/2026-12-23-clarify-generator-contracts/tasks.md)

[PR #154](https://github.com/DmitryEm506/Ru-BizGen/pull/154) включён в `dev` на ревизии `4f34e92`.

**13 · [Сохранение настроек и уведомления BELL](changes/archive/2026-12-24-verify-plugin-settings/proposal.md).** Изменение архивировано 24.12.2026. [Ревью](changes/archive/2026-12-24-verify-plugin-settings/review.md) пройдено с первого раунда без замечаний. BELL использует имя действия из меню и группу Ru BizGen. При одной регистрации хранилища плагин читает прежний профиль и сохраняет последующие изменения. Потерю настроек в исходной версии воспроизвести не удалось.

[Локальная проверка](changes/archive/2026-12-24-verify-plugin-settings/verification.md) охватила 7 568 быстрых тестов с учётом обеих локалей и 31 тест Driver без ошибок и пропусков. Перезапуск и обновление проверены на Windows 11 в IDEA IU-261.22158.277. Стендовая проверка не проводилась.

[Действующие требования](specs/plugin-settings/spec.md) · [Решение](changes/archive/2026-12-24-verify-plugin-settings/design.md) · [Схема](changes/archive/2026-12-24-verify-plugin-settings/infographic.md) · [Задачи](changes/archive/2026-12-24-verify-plugin-settings/tasks.md)

[PR #155](https://github.com/DmitryEm506/Ru-BizGen/pull/155) включён в `dev` на ревизии `1e8d44c`.

**14 · [Разделение публикаций Dokka](changes/archive/2026-12-24-separate-dokka-publications/proposal.md).** Изменение архивировано 24.12.2026. [Ревью](changes/archive/2026-12-24-separate-dokka-publications/review.md) пройдено с первого раунда без замечаний. В новой конфигурации только `main` обновляет стабильный сайт. Для `dev` сохраняется архив `dokka-dev-<SHA>`. Ссылки на исходники ведут к коммиту сборки.

Локально проверены 520 ссылок в каждой из двух ревизий и просмотр распакованного архива по HTTP. После перехода обеих веток остаются [четыре проверки на GitHub](changes/archive/2026-12-24-separate-dokka-publications/tasks.md#сценарии-для-проверки-на-стенде).

[Действующие требования](specs/dokka-publication/spec.md) · [Решение](changes/archive/2026-12-24-separate-dokka-publications/design.md) · [Схема](changes/archive/2026-12-24-separate-dokka-publications/infographic.md) · [Задачи](changes/archive/2026-12-24-separate-dokka-publications/tasks.md) · [Локальные проверки](changes/archive/2026-12-24-separate-dokka-publications/verification.md)

Далее по плану — **15 · `maintain-release-checks`**.

В последнем столбце таблиц указаны только содержательные зависимости.

Активные предложения и дельты требований лежат в `sdd/changes/<id>/`. После согласования идут проектирование, задачи, реализация, ревью и архивация. При архивации принятые требования попадают в `sdd/specs/<capability>/spec.md`, материалы изменения — в `sdd/changes/archive/`. План служит указателем. Новое поведение фиксируется в требованиях каждого изменения.

## 1. Корректность данных и MCP

| № | Аудит | Изменение | Что проверить перед закрытием | Зависит от |
|---|---|---|---|---|
| 01 | 1, 2, часть 7 | [`correct-russian-bank-details`](changes/archive/2026-12-20-correct-russian-bank-details/proposal.md) | IBAN сохраняет БИК и счёт, коррсчёт согласован с БИК. Проходят эталон SWIFT, проверка ключа и дистанции в 130 вызовов. | — |
| 02 | 3, 4 | [`validate-mcp-batches`](changes/archive/2026-12-20-validate-mcp-batches/proposal.md) | Проверить через HTTP 1000 уникальных UUID, 6 стран, пределы словарей и ошибку на 1001. Значение по умолчанию применяется при отсутствии count. Проверить дробь, строку, null, переполнение, объект, массив, дубли и partial. Отделить размер пакета от вероятности повторов. Проверить запуск по ссылке из README, настройку Codex, Claude Code и Cursor, пакет из трёх UUID, повторный запуск и откат. | — |
| 03 | 11 | [`restrict-local-mcp`](changes/archive/2026-12-20-restrict-local-mcp/proposal.md) | Локальные примеры Docker и Compose публикуют порт только на loopback. Проверить UID без прав root, запуск и /health, описать явную сетевую настройку и границу ответственности MCP-клиента. | — |

## 2. Доверие к проверкам

| № | Аудит | Изменение | Что проверить перед закрытием | Зависит от |
|---|---|---|---|---|
| 04 | 9 | [`stabilize-generator-tests`](changes/archive/2026-12-20-stabilize-generator-tests/proposal.md) | Проверить, что повтор корректной строки не ломает быстрый набор, а ошибка формата обнаруживается. Сохранить прежний запуск групп `*DUTest` и поиск дистанций. | — |
| 05 | 10 | [`restore-jmh-report`](changes/archive/2026-12-20-restore-jmh-report/proposal.md) | Обработать оба ключа метрики памяти JMH 1.36 и 1.37. Сохранить время при отсутствии метрики, исключить пустой успешный отчёт и неподтверждённые выводы. Проверить пути Windows и Linux, полноту полного прогона. | — |
| 06 | 12, 13 | [`publish-kover-report`](changes/archive/2026-12-20-publish-kover-report/proposal.md) | Формировать корневой HTML до выгрузки в ci-dev, ci-main, ci-all. Проверить index.html и непустой артефакт на чистом раннере. Отсутствие отчёта завершает шаг ошибкой. Включить MCP и обозначить исключённый UI. | — |

## 3. Поведение плагина и качество данных

| № | Аудит | Изменение | Что проверить перед закрытием | Зависит от |
|---|---|---|---|---|
| 07 | 7 | [`normalize-machine-digits`](changes/archive/2026-12-21-normalize-machine-digits/proposal.md) | Проверить все 13 затронутых типов на ru-RU и ar-EG в отдельных JVM, включая банковские регрессии из 01. Числовые поля содержат ASCII-цифры, контрольные разряды верны. | — |
| 08 | 5 | [`align-editor-preview`](changes/archive/2026-12-22-align-editor-preview/proposal.md) | Для одного результата текст и длина в предпросмотре совпадают со вставкой. Проверить три режима обрамления для UUID, адреса и страны, обновление настройки и описание на витрине. | — |
| 09 | 6, 13 | [`replace-editor-selection`](changes/archive/2026-12-22-replace-editor-selection/proposal.md) | Проверить замену выделения и вставку одного значения во все позиции, общий Undo, закрытый редактор и read-only. В Driver-тесте отключённого копирования сначала дождаться вставки, затем проверить маркер буфера. | — |
| 10 | 8 | [`verify-oktmo-directory`](changes/archive/2026-12-22-verify-oktmo-directory/proposal.md) | Выбрать и явно указать происхождение кодов и дату справочника. Разобрать Орёл и Березники, пять повторных ключей и тёзок из разных регионов. Сверить доступное число уникальных значений с MCP. | — |
| 11 | 8 | [`align-passport-mrz`](changes/archive/2026-12-23-align-passport-mrz/proposal.md) | Объединить справочники ФИО и MRZ. Проверить 60 пар фамилий, 100 имён, три формата ФИО, обе части MRZ по 44 символа, пол, контрольные цифры и примеры. | — |
| 12 | 8 | [`clarify-generator-contracts`](changes/archive/2026-12-23-clarify-generator-contracts/proposal.md) | Сверить примеры и формат реального ответа для страны, адреса, СНИЛС, MRZ, КПП. Отделить справочные коды SWIFT от случайных данных в описаниях и политике конфиденциальности. Сохранить совместимость строковых ответов. | — |

## 4. Сопровождение и выпуск

| № | Аудит | Изменение | Что проверить перед закрытием | Зависит от |
|---|---|---|---|---|
| 13 | 13 | [`verify-plugin-settings`](changes/archive/2026-12-24-verify-plugin-settings/proposal.md) | Проверить сохранение настроек и имён при перезапуске до изменения регистрации хранилища и после него. Проверить группу BELL и имя действия после переименования и сброса. | — |
| 14 | 13 | [`separate-dokka-publications`](changes/archive/2026-12-24-separate-dokka-publications/proposal.md) | Сверить сайт `main`, архив `dev`, права ручного запуска и стабильность сайта после завершения `dev` по [сценариям](changes/archive/2026-12-24-separate-dokka-publications/tasks.md#сценарии-для-проверки-на-стенде). | — |
| 15 | 13 | `maintain-release-checks` | Сверить версии в README и AGENTS.md с каталогом, прекратить отслеживание генерируемых lock-файлов. Проверить чистоту Git после сборки, актуальность LATEST_IDE и верификацию собранного ZIP по границам диапазона. | — |

## 5. Связанные реквизиты

| № | Основание | Изменение | Что проверить перед закрытием | Зависит от |
|---|---|---|---|---|
| 16 | Развитие | `add-bank-details-set` | Отдельный набор из БИК, расчётного и корреспондентского счетов. Проверить обе связи и контрольные ключи, согласовать формат для IDE и MCP. Существующие генераторы и сохранённые настройки остаются совместимыми. | 01 |
| 17 | Развитие | `add-legal-details-set` | Пара ИНН юридического лица и КПП с одним кодом инспекции. Проверить контрольную цифру, связь полей и совместимость одиночных генераторов. | Формат набора из 16, если он общий |

## Контрольные точки

- Для каждого изменения обновлять ссылку и статус в этом плане. При закрытии указывать проверяемый результат и оставшиеся ограничения.
- Сохранять существующие `GeneratorInfo.id`, имена и ключи MCP. Для добавления генераторов учитывать все пять мест регистрации и обновление иллюстраций из [AGENTS.md](../AGENTS.md).
- Для изменений генерации выполнять статистический и обычный прогоны последовательно, сохраняя результат первого до второго. Для изменений UI проверять затронутые сценарии Driver, для MCP — реальный HTTP, для поставки — полученный артефакт.
