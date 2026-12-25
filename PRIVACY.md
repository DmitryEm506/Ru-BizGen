# Политика конфиденциальности Ru BizGen

_Действует с 06.09.2026. Относится к плагину Ru BizGen для IDE на IntelliJ Platform и к MCP-серверу
`ru-bizgen-mcp` из этого же репозитория._

## Коротко

Ru BizGen не собирает, не передаёт и не хранит ваши персональные данные. У плагина нет ни телеметрии,
ни аналитики, ни единого сетевого вызова.

## Что плагин делает с данными

**Генерация происходит локально.** Все значения — ИНН, ОГРН, КПП, СНИЛС, БИК, SWIFT, IBAN, номера
счетов и карт, паспорта, ФИО, адреса, телефоны — вычисляются внутри процесса IDE из встроенных
справочников и генератора случайных чисел. Обращений к внешним сервисам нет.

**Только для тестирования.** Синтетические персональные данные могут случайно совпасть с данными реальных людей.
Использовать результаты в промышленных системах нельзя.

**Справочные данные.** Плагин и MCP-сервер выбирают страны, коды ОКТМО и SWIFT-8 из встроенных справочников.
Выборка ОКТМО из открытого справочника Росстата от 01.10.2026 охватывает все города раздела 2 и их муниципальные
образования. Для SWIFT-11 к коду SWIFT-8 добавляются три случайные цифры от 001 до 999. Ru BizGen не проверяет
актуальность банковского кода и существование филиала.

**Сети нет.** В коде плагина (`ru-bizgen-plugin`) и ядра генерации (`ru-bizgen-core`) отсутствуют
сетевые вызовы: ни HTTP-клиентов, ни сокетов, ни обращений к сервисам JetBrains или сторонним API.

**Телеметрии нет.** Плагин не считает запуски, не отправляет отчёты об ошибках и не регистрируется
в системе сбора статистики IDE.

## Что хранится на вашей машине

Единственный файл, который создаёт плагин, — `bizgen_plugin_settings.xml` в каталоге настроек вашей
IDE. В нём лежат только ваши предпочтения:

- список генераторов, их порядок и признак активности;
- пользовательские названия генераторов, если вы их переименовали;
- режим уведомлений;
- символ обрамления при вставке;
- признак копирования результата в буфер обмена.

Сгенерированные значения в этом файле не сохраняются. Файл не покидает вашу машину — если вы сами
не включили синхронизацию настроек IDE средствами JetBrains, которая работает по правилам JetBrains,
а не этого плагина.

## Буфер обмена и редактор

Плагин вставляет сгенерированное значение в активный редактор. Если включена соответствующая
настройка, значение дополнительно помещается в системный буфер обмена — и дальше живёт по правилам
вашей операционной системы, как любой скопированный текст.

## MCP-сервер

`ru-bizgen-mcp` запускается отдельно от плагина. Сервер генерирует значения на своей машине без запросов
к внешним сервисам и возвращает ответ подключённому MCP-клиенту. Телеметрии нет. Сервер не записывает
журнал запросов на диск и не сохраняет сгенерированные значения между вызовами. Клиент может сохранить
ответ или передать его дальше, например внешней модели. Это зависит от настроек и политики клиента.

При прямом запуске сервер по умолчанию слушает `127.0.0.1:8081` на хосте. В Docker сервер слушает
`0.0.0.0:8081` внутри контейнера. Локальный пример Docker и стандартная конфигурация Compose публикуют
порт на хосте по адресу `127.0.0.1:8081`. Если выбрать сетевой адрес хоста, к серверу могут получить
доступ другие машины. Встроенной аутентификации нет. Ограничить доступ должен тот, кто запускает сервер.
См. [настройки и ограничения Docker](README.md#локальный-запуск-через-compose).

## Что вне нашего контроля

Ваша IDE и JetBrains Marketplace собирают собственную статистику — например, факт установки плагина.
Это происходит по политике JetBrains и настраивается в самой IDE; плагин на это не влияет и доступа
к этим данным не имеет.

## Изменения политики

Актуальная версия документа всегда лежит в ветке `main` этого репозитория. История правок доступна
в git.

## Контакты

Вопросы и замечания — через issues репозитория: <https://github.com/DmitryEm506/Ru-BizGen/issues>

---

# Privacy Policy for Ru BizGen

_Effective 2026-09-06. Covers the Ru BizGen plugin for IntelliJ Platform IDEs and the `ru-bizgen-mcp`
server from the same repository._

## In short

Ru BizGen does not collect, transmit, or store your personal data. It has no telemetry, no analytics,
and makes no network calls at all.

## How the plugin handles data

**Generation is local.** Every value — INN, OGRN, KPP, SNILS, BIK, SWIFT, IBAN, bank account and card
numbers, passports, names, addresses, phone numbers — is computed inside the IDE process from bundled
reference data and a random number generator. No external services are contacted.

**For testing only.** Synthetic personal data may match a real person's details by chance.
Do not use the results in production systems.

**Reference data.** The plugin and MCP server select countries, OKTMO codes and SWIFT-8 codes from bundled lists.
The OKTMO data comes from Rosstat's public directory dated October 1, 2026. It covers all cities in section 2
and their municipalities. To generate SWIFT-11, Ru BizGen appends a random three-digit suffix from 001 to 999
to a SWIFT-8 code. It does not check whether the bank code is current or the branch exists.

**No network.** The plugin (`ru-bizgen-plugin`) and the generation core (`ru-bizgen-core`) contain no
network calls: no HTTP clients, no sockets, no requests to JetBrains or third-party APIs.

**No telemetry.** The plugin does not count invocations, does not send error reports, and does not
register with the IDE's usage statistics framework.

## What is stored on your machine

The only file the plugin creates is `bizgen_plugin_settings.xml` in your IDE configuration directory.
It holds your preferences only:

- the list of generators, their order, and whether each is enabled;
- custom generator names, if you renamed any;
- the notification mode;
- the quoting character used on insertion;
- whether the result is copied to the clipboard.

Generated values are not stored in this file. The file never leaves your machine unless you have
enabled JetBrains IDE settings sync yourself, which operates under JetBrains' rules rather than this
plugin's.

## Clipboard and editor

The plugin inserts the generated value into the active editor. If the corresponding setting is
enabled, the value is also placed on the system clipboard, where it is then governed by your operating
system like any other copied text.

## MCP server

`ru-bizgen-mcp` runs separately from the plugin. It generates values on the server machine without
calling external services and returns the result to the connected MCP client. The server collects no
telemetry, does not write a request log to disk and does not retain generated values between calls.
The client may store the response or forward it to an external model, depending on its settings and policies.

When run directly, the server listens on `127.0.0.1:8081` on the host by default. In Docker, it listens
on `0.0.0.0:8081` inside the container. The local Docker example and the default Compose configuration
publish the port on `127.0.0.1:8081` on the host. Choosing a network address on the host may allow
other machines to connect. The server has no built-in authentication. The operator is responsible for
restricting access. See [Docker configuration and limitations](README.md#локальный-запуск-через-compose).

## Outside our control

Your IDE and JetBrains Marketplace collect their own statistics, such as the fact that a plugin was
installed. That happens under JetBrains' policy and is configured in the IDE itself; the plugin does
not influence it and has no access to that data.

## Changes to this policy

The current version of this document always lives on the `main` branch of this repository. The
revision history is available in git.

## Contact

Questions and concerns: <https://github.com/DmitryEm506/Ru-BizGen/issues>
