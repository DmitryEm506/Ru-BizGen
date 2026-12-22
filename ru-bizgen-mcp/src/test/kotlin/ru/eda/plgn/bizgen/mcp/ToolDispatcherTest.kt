package ru.eda.plgn.bizgen.mcp

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import ru.eda.plgn.bizgen.core.generator.DictionaryGenerator
import ru.eda.plgn.bizgen.core.generator.Generator
import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfo
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider
import ru.eda.plgn.bizgen.core.generator_info.impl.oktmo.Oktmo11GeneratorInfo
import ru.eda.plgn.bizgen.core.generator_info.impl.oktmo.Oktmo8GeneratorInfo
import java.util.concurrent.Executors

/**
 * Тесты [ToolDispatcher].
 *
 * @author Dmitry_Emelyanenko
 */
@DisplayName("ToolDispatcher")
internal class ToolDispatcherTest {

  private val infos = GeneratorInfoProvider.generatorInfos

  @Nested
  @DisplayName("10.1 Одиночное выполнение для всех генераторов")
  inner class SingleExecutionCases {

    @Test
    @DisplayName("Обе формы ответа сохраняют ведущий ноль ОКТМО Барнаула")
    internal fun singleOktmo() {
      for (info in listOf(Oktmo8GeneratorInfo(), Oktmo11GeneratorInfo())) {
        val dictionary = info.generator as DictionaryGenerator
        assertTrue(info.example in dictionary.distinctValues)
        val fixed = object : GeneratorInfo<String> by info {
          override val generator = object : DictionaryGenerator by dictionary {
            override val distinctValues = listOf(info.example)
          }
        }
        with(ToolDispatcher.execute(info.category, TypeKeyResolver.resolve(info), 1, listOf(fixed))) {
          assertTrue(isError != true)
          assertEquals(info.example, (content.single() as TextContent).text)
          val data = checkNotNull(structuredContent).jsonObject
          assertEquals(JsonPrimitive(info.example), data.getValue("values").jsonArray.single())
        }
      }
    }

    @Test
    internal fun `Should execute all generators without errors`() {
      infos.forEach { info ->
        val typeKey = TypeKeyResolver.resolve(info)
        val result = ToolDispatcher.execute(info.category, typeKey, count = 1, infos = infos)

        result.isError shouldNotBe true
        result.content shouldHaveSize 1
        val text = (result.content.first() as TextContent).text
        text.shouldNotBeBlank()
      }
    }

    @Test
    @DisplayName("Банковские типы возвращают одну и ту же строку без кавычек в обоих представлениях")
    internal fun singleRussianBankDetails() {
      checkSingleValue("bank_account", Regex("30101810[0-9]{12}"))
      checkSingleValue("iban_ru", Regex("RU[0-9]{31}"))
    }

    private fun checkSingleValue(type: String, format: Regex) {
      val result = ToolDispatcher.execute(GeneratorCategory.BANKING, type, count = 1, infos = infos)
      val value = (result.content.single() as TextContent).text
      assertTrue(value.matches(format), value)
      val structured = checkNotNull(result.structuredContent).jsonObject
      assertEquals(type, structured.getValue("type").jsonPrimitive.content)
      assertEquals(1, structured.getValue("count").jsonPrimitive.intOrNull)
      assertEquals(value, structured.getValue("values").jsonArray.single().jsonPrimitive.content)
    }

    @Test
    internal fun `Should return structuredContent for single execution`() {
      val info = infos.first { it.id.startsWith("InnLegal_") }
      val result = ToolDispatcher.execute(info.category, TypeKeyResolver.resolve(info), count = 1, infos = infos)

      // Тул объявляет outputSchema, поэтому структурированный результат обязателен и при count = 1.
      result.structuredContent shouldNotBe null
    }
  }

  @Nested
  @DisplayName("10.2 Batch-генерация")
  inner class BatchCases {

    @Test
    internal fun `Should return 5 unique values when count is 5`() {
      val info = infos.first { it.id.startsWith("UUID_") }
      val result = ToolDispatcher.execute(info.category, TypeKeyResolver.resolve(info), count = 5, infos = infos)

      result.isError shouldNotBe true
      val text = (result.content.first() as TextContent).text
      val values = text.split("\n")
      values shouldHaveSize 5
      values.toSet() shouldHaveSize 5
    }

    @Test
    internal fun `Should return 1 value when count is 1`() {
      val info = infos.first { it.id.startsWith("Bik_") }
      val result = ToolDispatcher.execute(info.category, TypeKeyResolver.resolve(info), count = 1, infos = infos)

      result.isError shouldNotBe true
      val text = (result.content.first() as TextContent).text
      text.split("\n") shouldHaveSize 1
    }
  }

  @Test
  @DisplayName("Пакет больше дистанции сохраняет порядок первых вхождений")
  internal fun repeatedValues() {
    val source = listOf("A", "A", "B", "A", "C")
    var calls = 0
    val info = testGeneratorInfo { source[calls++] }
    val result = ToolDispatcher.execute(info.category, TypeKeyResolver.resolve(info), 3, listOf(info))
    assertEquals(5, calls)
    assertEquals("A\nB\nC", (result.content.single() as TextContent).text)
    val data = checkNotNull(result.structuredContent).jsonObject
    assertEquals(listOf("A", "B", "C"), data.getValue("values").jsonArray.map { it.jsonPrimitive.content })
    assertEquals("false", data.getValue("partial").toString())
    assertEquals("3", data.getValue("count").toString())
    assertEquals("3", data.getValue("requestedCount").toString())
  }

  @Test
  @DisplayName("Одновременные максимальные выборки не меняют общий снимок")
  internal fun concurrentDictionaries() {
    checkConcurrentBatches("oktmo8", 1000)
    checkConcurrentBatches("country", 246)
  }

  private fun checkConcurrentBatches(type: String, count: Int) {
    val info = infos.single { TypeKeyResolver.resolve(it) == type }
    val dictionary = info.generator as DictionaryGenerator
    val original = dictionary.distinctValues.toList()
    val expected = original.toSet()
    Executors.newFixedThreadPool(4).use { pool ->
      val requests = List(8) {
        pool.submit<List<String>> {
          val response = ToolDispatcher.execute(info.category, type, count, infos)
          checkNotNull(response.structuredContent).jsonObject.getValue("values").jsonArray.map { it.jsonPrimitive.content }
        }
      }
      for (request in requests) {
        val values = request.get()
        assertEquals(count, values.size)
        assertEquals(count, values.toSet().size)
        assertTrue(expected.containsAll(values))
      }
    }
    assertEquals(original, dictionary.distinctValues)
  }

  @Nested
  @DisplayName("10.4 count > MAX_COUNT")
  inner class MaxCountCases {

    @Test
    internal fun `Should return isError true when count exceeds MAX_COUNT`() {
      val info = infos.first { it.id.startsWith("UUID_") }
      val result = ToolDispatcher.execute(
        info.category, TypeKeyResolver.resolve(info),
        count = ToolDispatcher.MAX_COUNT + 1, infos = infos,
      )

      result.isError shouldBe true
      val text = (result.content.first() as TextContent).text
      text shouldContain "count"
      text shouldContain ToolDispatcher.MAX_COUNT.toString()
    }
  }

  @Nested
  @DisplayName("10.5 Несуществующий type")
  inner class InvalidTypeCases {

    @Test
    internal fun `Should return isError true for non-existent type`() {
      val result = ToolDispatcher.execute(
        GeneratorCategory.LEGAL, type = "nonexistent_type", count = 1, infos = infos,
      )

      result.isError shouldBe true
      val text = (result.content.first() as TextContent).text
      text shouldContain "не найден"
    }
  }

  @Nested
  @DisplayName("10.6 Type из другой категории")
  inner class CrossCategoryCases {

    @Test
    internal fun `Should return isError true for type from different category`() {
      val ibanInfo = infos.first { it.id.startsWith("IbanRu_") }
      val ibanTypeKey = TypeKeyResolver.resolve(ibanInfo)

      val result = ToolDispatcher.execute(
        GeneratorCategory.LEGAL, type = ibanTypeKey, count = 1, infos = infos,
      )

      result.isError shouldBe true
      val text = (result.content.first() as TextContent).text
      text shouldContain "не найден"
    }
  }

  @Nested
  @DisplayName("10.7 structuredContent")
  inner class StructuredContentCases {

    @Test
    internal fun `Should contain structuredContent with type count values when count is 3`() {
      val info = infos.first { it.id.startsWith("UUID_") }
      val typeKey = TypeKeyResolver.resolve(info)
      val result = ToolDispatcher.execute(info.category, typeKey, count = 3, infos = infos)

      result.isError shouldNotBe true
      val structured = result.structuredContent
      structured shouldNotBe null

      structured!!.jsonObject["type"]!!.jsonPrimitive.content shouldBe typeKey
      structured.jsonObject["count"]!!.jsonPrimitive.intOrNull shouldBe 3
      structured.jsonObject["values"]!!.jsonArray shouldHaveSize 3
    }

    @Test
    internal fun `Should contain structuredContent when count is 1`() {
      val info = infos.first { it.id.startsWith("UUID_") }
      val typeKey = TypeKeyResolver.resolve(info)
      val result = ToolDispatcher.execute(info.category, typeKey, count = 1, infos = infos)

      val structured = result.structuredContent
      structured shouldNotBe null

      structured!!.jsonObject["type"]!!.jsonPrimitive.content shouldBe typeKey
      structured.jsonObject["count"]!!.jsonPrimitive.intOrNull shouldBe 1
      structured.jsonObject["values"]!!.jsonArray shouldHaveSize 1
      structured.jsonObject["requestedCount"]!!.jsonPrimitive.intOrNull shouldBe 1
    }

    @Test
    internal fun `Should always declare every field required by outputSchema`() {
      val info = infos.first { it.id.startsWith("UUID_") }
      val result = ToolDispatcher.execute(info.category, TypeKeyResolver.resolve(info), count = 2, infos = infos)

      val structured = result.structuredContent!!.jsonObject

      listOf("type", "count", "values", "requestedCount", "partial").forEach { field ->
        structured.keys shouldContain field
      }
    }
  }

  @Nested
  @DisplayName("10.8 partial=true при низкой энтропии")
  inner class PartialCases {

    @Test
    internal fun `Should return partial true for low entropy generator`() {
      var calls = 0
      val lowEntropyInfo = testGeneratorInfo {
        calls++
        "A"
      }
      val allInfos = infos + lowEntropyInfo
      val typeKey = TypeKeyResolver.resolve(lowEntropyInfo)

      val result = ToolDispatcher.execute(
        lowEntropyInfo.category, typeKey, count = 5, infos = allInfos,
      )

      result.isError shouldNotBe true
      val structured = result.structuredContent
      structured shouldNotBe null

      assertEquals(15, calls)
      assertEquals("A", (result.content.single() as TextContent).text)
      assertEquals("5", structured!!.jsonObject.getValue("requestedCount").toString())
      assertEquals("A", structured.jsonObject.getValue("values").jsonArray.single().jsonPrimitive.content)
      assertEquals("true", structured.jsonObject.getValue("partial").jsonPrimitive.content)
      assertEquals(1, structured.jsonObject.getValue("count").jsonPrimitive.intOrNull)
    }
  }

  @Nested
  @DisplayName("10.9 CancellationException не маскируется")
  inner class CancellationExceptionCases {

    @Test
    internal fun `Should rethrow CancellationException instead of swallowing`() {
      val cancellingInfo = cancellingGeneratorInfo()
      val allInfos = infos + cancellingInfo
      val typeKey = TypeKeyResolver.resolve(cancellingInfo)

      assertThrows<CancellationException> {
        ToolDispatcher.execute(cancellingInfo.category, typeKey, count = 1, infos = allInfos)
      }
    }
  }

  @Nested
  @DisplayName("10.10 Бизнес-исключения")
  inner class BusinessExceptionCases {

    @Test
    internal fun `Should return isError true with message for IllegalStateException`() {
      val failingInfo = failingGeneratorInfo(IllegalStateException("business error"))
      val allInfos = infos + failingInfo
      val typeKey = TypeKeyResolver.resolve(failingInfo)

      val result = ToolDispatcher.execute(failingInfo.category, typeKey, count = 1, infos = allInfos)

      result.isError shouldBe true
      val text = (result.content.first() as TextContent).text
      text shouldContain "business error"
    }
  }

  private fun testGeneratorInfo(next: () -> String): GeneratorInfo<String> =
    object : GeneratorInfo<String> {
      override val id: String = "ConstantGen_aabbccdd-1111-2222-3333-444455556666"
      override val name: String = "Constant Generator"
      override val category: GeneratorCategory = GeneratorCategory.TECHNICAL
      override val detailedDescription: String = "Always returns the same value"
      override val example: String = "CONST"
      override val generator: Generator<String> = object : Generator<String> {
        override val uniqueDistance: Int = 1
        override fun generate(): GeneratorResult<String> = next().let { GeneratorResult(it, it) }
      }
    }

  private fun failingGeneratorInfo(exception: RuntimeException): GeneratorInfo<String> =
    object : GeneratorInfo<String> {
      override val id: String = "FailingGen_aabbccdd-1111-2222-3333-444455556666"
      override val name: String = "Failing Generator"
      override val category: GeneratorCategory = GeneratorCategory.TECHNICAL
      override val detailedDescription: String = "Always fails"
      override val example: String = "FAIL"
      override val generator: Generator<String> = object : Generator<String> {
        override val uniqueDistance: Int = 130
        override fun generate(): GeneratorResult<String> = throw exception
      }
    }

  private fun cancellingGeneratorInfo(): GeneratorInfo<String> =
    object : GeneratorInfo<String> {
      override val id: String = "CancellingGen_aabbccdd-1111-2222-3333-444455556666"
      override val name: String = "Cancelling Generator"
      override val category: GeneratorCategory = GeneratorCategory.TECHNICAL
      override val detailedDescription: String = "Throws CancellationException"
      override val example: String = "CANCEL"
      override val generator: Generator<String> = object : Generator<String> {
        override val uniqueDistance: Int = 130
        override fun generate(): GeneratorResult<String> = throw CancellationException("cancelled")
      }
    }

  private fun String.shouldNotBeBlank(): String = also {
    require(isNotBlank()) { "String should not be blank" }
  }
}
