package ru.eda.plgn.bizgen.mcp

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import ru.eda.plgn.bizgen.core.fixture.assertCountryDirectory
import ru.eda.plgn.bizgen.core.fixture.assertValidAddress
import ru.eda.plgn.bizgen.core.fixture.assertValidCountry
import ru.eda.plgn.bizgen.core.fixture.assertValidKpp
import ru.eda.plgn.bizgen.core.fixture.assertValidMrz
import ru.eda.plgn.bizgen.core.fixture.assertValidSwift8
import ru.eda.plgn.bizgen.core.fixture.assertValidSwift11
import ru.eda.plgn.bizgen.core.fixture.shouldHaveValidSnilsChecksum
import ru.eda.plgn.bizgen.core.generator.DictionaryGenerator
import ru.eda.plgn.bizgen.core.generator.Generator
import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfo
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

private const val SESSION_HEADER = "Mcp-Session-Id"
private const val PROTOCOL_HEADER = "MCP-Protocol-Version"

/** Проверяет пакетный контракт с настоящей сериализацией запросов через Netty. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
internal class McpHttpTest {
  private val calls = AtomicInteger()
  private val probe = object : GeneratorInfo<String> {
    override val id = "Probe_aabbccdd-1111-2222-3333-444455556666"
    override val name = "Счётчик"
    override val category = GeneratorCategory.TECHNICAL
    override val detailedDescription = "Проверяет отсутствие вызовов при ошибке"
    override val example = "1"
    override val generator = object : Generator<String> {
      override val uniqueDistance = 1
      override fun generate(): GeneratorResult<String> = GeneratorResult(calls.incrementAndGet().toString(), "")
    }
  }
  private val infos = GeneratorInfoProvider.generatorInfos
  private val contractTypes = setOf("country", "address", "snils", "kpp", "foreign_passport_ru_mrz", "swift_ru8", "swift_ru11")
  private val dictionaryLimits = mapOf("country" to 246, "swift_ru8" to 100, "oktmo8" to 1000, "oktmo11" to 1000)
  private val server = bizGenHttpServer("127.0.0.1", 0, infos + probe, "test")
  private val client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()
  private lateinit var uri: URI
  private var session: String? = null
  private var protocol = "2025-11-25"
  private var nextId = 0

  @BeforeAll
  fun start() {
    server.start(wait = false)
    val port = runBlocking { server.engine.resolvedConnectors().single().port }
    uri = URI("http://127.0.0.1:$port/mcp")
    val init = rpc("initialize", """{"protocolVersion":"$protocol","clientInfo":{"name":"test","version":"1"},"capabilities":{}}""")
    protocol = init.getValue("protocolVersion").jsonPrimitive.content
    rpc("notifications/initialized", "{}", notification = true)
  }

  @AfterAll
  fun stop() {
    try {
      client.shutdownNow()
    } finally {
      server.stop(0, 1000)
    }
  }

  @Test
  @DisplayName("Отсутствующее количество означает один результат")
  fun defaultCount() {
    success(call("uuid"), "uuid", 1)
  }

  @Test
  @DisplayName("Целые значения принимаются без округления при разных формах записи")
  fun integerForms() {
    for (token in listOf("3", "3.0", "3e0", "30e-1")) {
      success(call("uuid", token), "uuid", 3)
    }
  }

  @Test
  @DisplayName("Строки, логические значения, null и составные типы отклоняются до генерации")
  fun invalidTypes() {
    listOf("\"3\"", "\"two\"", "null", "true", "false", "{}", "[]").forEach(::reject)
  }

  @Test
  @DisplayName("Дроби, выход за диапазон и переполнение не дают успешного ответа")
  fun invalidNumbers() {
    listOf("2.5", "2.0000000000000001", "0", "-1", "1001", "2147483648", "1e100", "1e-100", "1e2147483648").forEach(::reject)
  }

  @Test
  @DisplayName("Размер пакета не ограничен дистанцией и размером чужого справочника")
  fun largeBatches() {
    for (count in listOf(131, 1000)) {
      val values = success(call("uuid", count.toString()), "uuid", count)
      assertEquals(count, values.map(UUID::fromString).toSet().size)
    }
    success(call("swift_ru11", "101"), "swift_ru11", 101)
  }

  @Test
  @DisplayName("Схема описывает происхождение данных, примеры типов и пределы справочников")
  fun discovery() {
    val tools = rpc("tools/list", "{}").getValue("tools").jsonArray
    assertEquals(5, tools.size)
    for (category in GeneratorCategory.entries) {
      val name = "ru-bizgen_generator_${category.name.lowercase()}"
      val tool = tools.single { it.jsonObject["name"] == JsonPrimitive(name) }.jsonObject
      val description = tool.getValue("description").jsonPrimitive.content
      assertTrue("Тестовые данные" in description && "встроенные справочники" in description && "случайную генерацию" in description)
      assertFalse("не относятся к реальным субъектам" in description || "фейковые" in description, description)
      val input = tool.getValue("inputSchema").jsonObject
      val properties = input.getValue("properties").jsonObject
      val count = properties.getValue("count").jsonObject
      assertEquals("integer", count.getValue("type").jsonPrimitive.content)
      assertEquals("1", count["minimum"].toString())
      assertEquals("1", count["default"].toString())
      assertEquals("1000", count["maximum"].toString())
      assertEquals(listOf("type"), input.getValue("required").jsonArray.map { it.jsonPrimitive.content })
      val type = properties.getValue("type").jsonObject
      val expected = (infos + probe).filter { it.category == category }
      assertEquals(expected.map(TypeKeyResolver::resolve), type.getValue("enum").jsonArray.map { it.jsonPrimitive.content })
      val descriptions = type.getValue("description").jsonPrimitive.content.split("\n\n")
      for (info in expected) {
        val key = TypeKeyResolver.resolve(info)
        val line = descriptions.single { it.startsWith("$key:") }
        if (key in contractTypes) {
          assertTrue(line.startsWith("$key: ${info.detailedDescription} (пример: ${info.example})"), line)
        }
        if (info.generator is DictionaryGenerator) {
          assertTrue(line.contains("Максимум для count — ${dictionaryLimits.getValue(key)}."), line)
        }
      }
    }
  }

  private fun infoFor(type: String) = infos.single { TypeKeyResolver.resolve(it) == type }

  private fun dictionary(type: String) = (infoFor(type).generator as DictionaryGenerator).distinctValues.toSet()

  @Test
  @DisplayName("Строки без count соответствуют тем же правилам, что и примеры")
  fun contractValues() {
    val countries = dictionary("country")
    val codes = dictionary("swift_ru8")
    fun checkType(type: String, check: (String) -> Unit) {
      check(infoFor(type).example)
      check(success(call(type), type, 1).single())
    }

    checkType("country") { assertValidCountry(it, countries) }
    checkType("address", ::assertValidAddress)
    checkType("snils") { it.shouldHaveValidSnilsChecksum() }
    checkType("swift_ru8") { assertValidSwift8(it, codes) }
    checkType("swift_ru11") { assertValidSwift11(it, codes) }
    success(call("inn_legal"), "inn_legal", 1)
    checkType("kpp", ::assertValidKpp)
  }

  @Test
  @DisplayName("Запятые внутри стран и адресов не разделяют элементы пакета")
  fun geoBatches() {
    val countries = dictionary("country")
    success(call("country", "2"), "country", 2).forEach { assertValidCountry(it, countries) }
    success(call("address", "2"), "address", 2).forEach(::assertValidAddress)
  }

  @Test
  @DisplayName("Справочники допускают короткий и максимальный пакет, отклоняют лишнее значение")
  fun dictionaries() {
    val requests = mapOf("country" to 6, "swift_ru8" to 4, "oktmo8" to 11, "oktmo11" to 11)
    for (entry in requests) {
      val type = entry.key
      val count = entry.value
      val expected = dictionary(type)
      val limit = dictionaryLimits.getValue(type)
      val sample = success(call(type, count.toString()), type, count)
      assertTrue(expected.containsAll(sample))
      val batch = success(call(type, limit.toString()), type, limit)
      if (expected.size <= limit) assertEquals(expected, batch.toSet())
      else assertTrue(expected.containsAll(batch))

      when (type) {
        "country" -> {
          assertCountryDirectory(batch)
          assertTrue(infoFor(type).example in batch)
          batch.forEach { assertValidCountry(it, expected) }
        }
        "swift_ru8" -> {
          batch.forEach { assertValidSwift8(it, expected) }
          assertValidSwift8(infoFor(type).example, batch)
          assertValidSwift11(infoFor("swift_ru11").example, batch)
          assertValidSwift11(success(call("swift_ru11"), "swift_ru11", 1).single(), batch)
        }
      }

      val error = call(type, (limit + 1).toString())
      assertEquals("true", error["isError"].toString())
      assertFalse("structuredContent" in error)
      val message = text(error)
      assertTrue("count" in message && limit.toString() in message, message)
      if (limit < 1000) assertTrue(type in message, message)
      else assertTrue("от 1 до 1000" in message, message)
    }
  }

  @Test
  @DisplayName("Описание MRZ содержит обе части и полный пример из метаданных")
  fun mrzDescription() {
    val type = "foreign_passport_ru_mrz"
    val info = infoFor(type)
    val personal = rpc("tools/list", "{}").getValue("tools").jsonArray.single {
      it.jsonObject["name"] == JsonPrimitive("ru-bizgen_generator_personal")
    }.jsonObject
    val properties = personal.getValue("inputSchema").jsonObject.getValue("properties").jsonObject
    val description = properties.getValue("type").jsonObject.getValue("description").jsonPrimitive.content
    val line = description.split("\n\n").single { it.startsWith("$type:") }
    assertTrue("88 символов" in line && "две части по 44" in line.lowercase() && "без разделителя" in line, line)
    assertTrue("(пример: ${info.example})" in line, line)
    assertValidMrz(info.example)
  }

  @Test
  @DisplayName("Без count обе формы ответа содержат одну согласованную MRZ")
  fun mrzDefaultCount() {
    val type = "foreign_passport_ru_mrz"
    assertValidMrz(success(call(type), type, 1).single())
  }

  @Test
  @DisplayName("Одиночные ответы всех типов сохраняют обе формы результата")
  fun singleResults() {
    infos.map(TypeKeyResolver::resolve).forEach { type -> success(call(type, "1"), type, 1) }
  }

  private fun reject(token: String) {
    val before = calls.get()
    val response = call("probe", token)
    assertEquals(before, calls.get(), token)
    assertEquals("true", response["isError"].toString(), token)
    assertFalse("structuredContent" in response)
    val message = text(response)
    assertTrue("count" in message && "1000" in message && "kotlinx" !in message, message)
  }

  private fun success(response: JsonObject, type: String, count: Int): List<String> {
    assertFalse(response["isError"]?.jsonPrimitive?.boolean == true, text(response))
    val data = response.getValue("structuredContent").jsonObject
    val values = data.getValue("values").jsonArray.map {
      assertTrue(it.jsonPrimitive.isString, "Ожидалась строка для $type, получено $it")
      it.jsonPrimitive.content
    }
    assertEquals(type, data.getValue("type").jsonPrimitive.content)
    assertEquals(count, data.getValue("count").jsonPrimitive.int)
    assertEquals(count, data.getValue("requestedCount").jsonPrimitive.int)
    assertFalse(data.getValue("partial").jsonPrimitive.boolean)
    assertEquals(count, values.size)
    assertEquals(count, values.distinct().size)
    assertEquals(values.joinToString("\n"), text(response))
    return values
  }

  private fun text(response: JsonObject) =
    response.getValue("content").jsonArray.single().jsonObject.getValue("text").jsonPrimitive.content

  private fun call(type: String, token: String? = null): JsonObject {
    val category = (infos + probe).first { TypeKeyResolver.resolve(it) == type }.category.name.lowercase()
    val count = token?.let { ""","count":$it""" }.orEmpty()
    return rpc("tools/call", """{"name":"ru-bizgen_generator_$category","arguments":{"type":"$type"$count}}""")
  }

  // Вставляем JSON-токен как есть, чтобы клиент не округлил дробь до отправки.
  private fun rpc(method: String, params: String, notification: Boolean = false): JsonObject {
    val id = if (notification) "" else """"id":${++nextId},"""
    val body = """{"jsonrpc":"2.0",$id"method":"$method","params":$params}"""
    val request = HttpRequest.newBuilder(uri)
      .timeout(Duration.ofSeconds(15))
      .header("Content-Type", "application/json")
      .header("Accept", "application/json, text/event-stream")
      .POST(HttpRequest.BodyPublishers.ofString(body))
    session?.let { request.header(SESSION_HEADER, it) }
    if (method != "initialize") request.header(PROTOCOL_HEADER, protocol)
    val response = client.send(request.build(), HttpResponse.BodyHandlers.ofString())
    assertTrue(response.statusCode() in 200..299, response.body())
    response.headers().firstValue(SESSION_HEADER).ifPresent { session = it }
    if (notification) return JsonObject(emptyMap())
    val raw = response.body()
    val json = raw.lineSequence().firstOrNull { it.startsWith("data:") }?.substringAfter(':') ?: raw
    val envelope = Json.parseToJsonElement(json).jsonObject
    assertEquals(nextId, envelope.getValue("id").jsonPrimitive.int)
    return envelope.getValue("result").jsonObject
  }
}
