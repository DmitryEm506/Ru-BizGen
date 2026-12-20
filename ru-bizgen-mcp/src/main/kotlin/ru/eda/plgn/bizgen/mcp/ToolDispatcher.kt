package ru.eda.plgn.bizgen.mcp

import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.putJsonArray
import org.slf4j.LoggerFactory
import ru.eda.plgn.bizgen.core.generator.DictionaryGenerator
import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfo

/**
 * Диспетчер категорийных MCP-тулов.
 *
 * Пять категорийных инструментов передают сюда `(category, type, count)`.
 *
 * Lookup-таблица `Map<Pair<GeneratorCategory, String>, GeneratorInfo<*>>` строится
 * один раз для каждого списка генераторов и кэшируется (см. [lookupFor]). Ключ —
 * `(category, typeKey)`, где `typeKey` вычисляется через [TypeKeyResolver].
 *
 * Успешный результат всегда содержит `structuredContent` по схеме, объявленной тулом
 * в `outputSchema`: спецификация MCP требует, чтобы при объявленной выходной схеме
 * структурированный результат присутствовал в каждом неошибочном ответе.
 *
 * @author Dmitry_Emelyanenko
 */
object ToolDispatcher {

  private val logger = LoggerFactory.getLogger("ToolDispatcher")

  /** Максимальное количество значений в одном вызове (защита от abuse). */
  const val MAX_COUNT: Int = 1_000

  /** Множитель попыток для bounded retry при дедупликации. */
  private const val RETRY_MULTIPLIER: Int = 3

  /**
   * Закэшированная lookup-таблица вместе со списком, из которого она построена.
   *
   * @property infos список генераторов, по которому построена [lookup]
   * @property lookup таблица `(категория, type-key) -> генератор`
   */
  private class LookupCache(
    val infos: List<GeneratorInfo<*>>,
    val lookup: Map<Pair<GeneratorCategory, String>, GeneratorInfo<*>>,
  )

  /**
   * Кэш последней построенной lookup-таблицы.
   *
   * В проде [execute] всегда получает один и тот же список `GeneratorInfoProvider.generatorInfos`,
   * поэтому сравнения по ссылке достаточно. Тесты передают собственные списки — для них таблица
   * просто перестраивается. Гонка безопасна: в худшем случае таблица построится дважды,
   * а сам результат неизменяемый.
   */
  @Volatile
  private var lookupCache: LookupCache? = null

  /**
   * Выполняет генерацию для заданных параметров.
   *
   * @param category категория генератора
   * @param type type-key генератора (например, `inn_legal`)
   * @param count количество значений (1 по умолчанию)
   * @param infos список всех генераторов для построения lookup
   * @return MCP-результат
   */
  fun execute(
    category: GeneratorCategory,
    type: String,
    count: Int = 1,
    infos: List<GeneratorInfo<*>>,
  ): CallToolResult {
    val lookup = lookupFor(infos)
    val key = category to type

    val info = lookup[key]
      ?: return errorResult(
        "Генератор с type='$type' в категории ${category.name} не найден. " +
          "Доступные type в категории: ${availableTypes(lookup, category)}"
      )

    if (count !in 1..MAX_COUNT) return invalidCount()

    val dictionary = info.generator as? DictionaryGenerator ?: return generateValues(info, type, count)
    val limit = dictionaryLimit(dictionary)
    if (count > limit) {
      return errorResult("Для типа $type параметр count не может превышать $limit")
    }
    val entries = dictionary.distinctValues
    val values = if (count == 1) listOf(entries.random()) else entries.shuffled().take(count)
    return success(type, count, values)
  }

  /** Общая ошибка проверки исходного JSON и прямого вызова диспетчера. */
  internal fun invalidCount(): CallToolResult =
    errorResult("Параметр count должен быть целым числом от 1 до $MAX_COUNT")

  /** Максимум для описания типа в tools/list, если генератор выдаёт готовые строки справочника. */
  internal fun dictionaryLimit(info: GeneratorInfo<*>): Int? =
    (info.generator as? DictionaryGenerator)?.let { dictionaryLimit(it) }

  private fun dictionaryLimit(generator: DictionaryGenerator): Int =
    minOf(MAX_COUNT, generator.distinctValues.size)

  /**
   * Генерирует [count] уникальных значений с bounded retry.
   */
  private fun generateValues(
    info: GeneratorInfo<*>,
    type: String,
    count: Int,
  ): CallToolResult {
    val values = LinkedHashSet<String>(count)
    val maxAttempts = count * RETRY_MULTIPLIER
    var attempts = 0

    while (values.size < count && attempts < maxAttempts) {
      try {
        val result = info.generator.generate()
        values.add(result.value.toString())
      } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) {
          throw e
        }
        logger.error("Ошибка генерации (type='{}', попытка {}): {}", type, attempts + 1, e.message, e)
        return errorResult("Ошибка генерации: ${e.message ?: e.javaClass.simpleName}")
      }
      attempts++
    }

    return success(type, count, values)
  }

  private fun success(type: String, count: Int, values: Collection<String>): CallToolResult {
    val isPartial = values.size < count

    logger.debug("Инструмент type='{}' выполнен: {}/{} значений (partial={})", type, values.size, count, isPartial)

    return CallToolResult(
      content = listOf(TextContent(values.joinToString("\n"))),
      structuredContent = buildStructuredContent(type, count, values, isPartial),
    )
  }

  /**
   * Строит `structuredContent` для batch-результата.
   */
  private fun buildStructuredContent(
    type: String,
    count: Int,
    values: Collection<String>,
    isPartial: Boolean,
  ): JsonObject = buildJsonObject {
    put("type", JsonPrimitive(type))
    put("count", JsonPrimitive(values.size))
    putJsonArray("values") {
      values.forEach { add(JsonPrimitive(it)) }
    }
    // Поле присутствует всегда, чтобы ответ соответствовал outputSchema без опциональных ветвей.
    put("partial", JsonPrimitive(isPartial))
    put("requestedCount", JsonPrimitive(count))
  }

  /**
   * Возвращает lookup-таблицу для [infos], переиспользуя ранее построенную.
   *
   * @param infos список генераторов
   * @return таблица `(категория, type-key) -> генератор`
   */
  private fun lookupFor(infos: List<GeneratorInfo<*>>): Map<Pair<GeneratorCategory, String>, GeneratorInfo<*>> {
    lookupCache?.let { cached ->
      if (cached.infos === infos) return cached.lookup
    }

    return buildLookup(infos).also { lookupCache = LookupCache(infos, it) }
  }

  private fun buildLookup(infos: List<GeneratorInfo<*>>): Map<Pair<GeneratorCategory, String>, GeneratorInfo<*>> =
    infos.associateBy { info ->
      info.category to TypeKeyResolver.resolve(info)
    }

  private fun availableTypes(
    lookup: Map<Pair<GeneratorCategory, String>, GeneratorInfo<*>>,
    category: GeneratorCategory,
  ): String = lookup.keys
    .filter { it.first == category }
    .map { it.second }
    .sorted()
    .joinToString(", ")

  private fun errorResult(message: String): CallToolResult =
    CallToolResult(
      content = listOf(TextContent(message)),
      isError = true,
    )
}
