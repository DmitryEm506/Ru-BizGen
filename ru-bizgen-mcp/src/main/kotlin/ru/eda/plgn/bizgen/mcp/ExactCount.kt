package ru.eda.plgn.bizgen.mcp

import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.request.path
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readBuffer
import kotlinx.io.readByteArray
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal

// Предел StreamableHttpServerTransport в MCP Kotlin SDK 0.16.0.
private const val BODY_LIMIT = 4L * 1024 * 1024

/**
 * SDK при JSONRPCRequest.fromJSON() повторно кодирует числа через Double.
 * Приводим count к целому или JsonNull до этого шага. Ошибку возвращает сам инструмент.
 */
internal val ExactCount = createApplicationPlugin("ExactCount") {
  onCallReceive { call ->
    if (call.request.path() != "/mcp") return@onCallReceive
    transformBody { channel ->
      val bytes = channel.readBuffer(BODY_LIMIT + 1).readByteArray()
      // Сохраняем штатный отказ SDK на слишком большое тело и некорректный JSON.
      ByteReadChannel(if (bytes.size > BODY_LIMIT) bytes else normalizeCount(bytes))
    }
  }
}

private fun normalizeCount(bytes: ByteArray): ByteArray {
  val body = try {
    Json.parseToJsonElement(bytes.decodeToString())
  } catch (_: SerializationException) {
    return bytes
  }
  val normalized = when (body) {
    is JsonArray -> JsonArray(body.map(::normalizeRequest))
    else -> normalizeRequest(body)
  }
  return if (body == normalized) bytes else normalized.toString().encodeToByteArray()
}

private fun normalizeRequest(request: JsonElement): JsonElement {
  if (request !is JsonObject || request["method"] != JsonPrimitive("tools/call")) return request
  val params = request["params"] as? JsonObject ?: return request
  val arguments = params["arguments"] as? JsonObject ?: return request
  val count = arguments["count"] ?: return request
  val integer = parseCount(count)?.let { JsonPrimitive(it) } ?: JsonNull
  if (integer == count) return request
  val updated = JsonObject(arguments + ("count" to integer))
  return JsonObject(request + ("params" to JsonObject(params + ("arguments" to updated))))
}

/** Только отсутствие ключа даёт единицу. JsonNull и строки не являются числами. */
internal fun parseCount(element: JsonElement?): Int? {
  if (element == null) return 1
  if (element !is JsonPrimitive || element.isString) return null
  val number = element.content.toBigDecimalOrNull() ?: return null
  if (number < BigDecimal.ONE || number > ToolDispatcher.MAX_COUNT.toBigDecimal()) return null
  return try {
    number.intValueExact()
  } catch (_: ArithmeticException) {
    null
  }
}
