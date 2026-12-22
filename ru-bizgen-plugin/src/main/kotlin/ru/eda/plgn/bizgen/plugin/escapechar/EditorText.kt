package ru.eda.plgn.bizgen.plugin.escapechar

import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.utils.withEscape
import ru.eda.plgn.bizgen.plugin.di.getBizGenService

/** В режиме двойных кавычек сохраняет формат генератора, включая многострочные комментарии геоданных. */
internal fun GeneratorResult<*>.editorText(): String {
  val quote = getBizGenService<EscapeCharSettingsServiceView>().getEscapeChar()
  return if (quote == "\"") toEditor else toClipboard.toString().withEscape(quote)
}
