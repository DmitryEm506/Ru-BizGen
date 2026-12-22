package ru.eda.plgn.bizgen.plugin.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.testFramework.PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue
import com.intellij.testFramework.TestActionEvent
import com.intellij.testFramework.junit5.TestDisposable
import com.intellij.ui.InplaceButton
import com.intellij.util.ui.UIUtil
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import ru.eda.plgn.bizgen.core.generator.Generator
import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.plugin.BaseIdeaTest
import ru.eda.plgn.bizgen.plugin.actions.BaseGeneratorAction
import ru.eda.plgn.bizgen.plugin.actions.BizGenSelectedActionEvent
import ru.eda.plgn.bizgen.plugin.notification.NotificationService
import ru.eda.plgn.bizgen.plugin.settings.BizGenAppSettingsRepository
import ru.eda.plgn.bizgen.plugin.settings.model.BizGenAppSettings
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.util.UUID
import javax.swing.JComponent
import javax.swing.JRadioButton
import javax.swing.SwingUtilities

/** Сверяет документ предпросмотра с фактической вставкой на фиксированных результатах. */
internal class EditorPreviewTest : BaseIdeaTest(openProject = true) {
  private lateinit var editor: Editor
  private val configurable = AppSettingsConfigurable()
  private lateinit var panel: JComponent
  private val clipboard: String?
    get() = CopyPasteManager.getInstance().getContents(DataFlavor.stringFlavor) as? String

  private val previewText: String
    get() = EditorFactory.getInstance().allEditors.single {
      SwingUtilities.isDescendingFrom(it.component, panel)
    }.document.text

  @BeforeEach
  fun prepare(@TestDisposable disposable: Disposable) {
    suppressVueLspUncaughtExceptions()
    val settings = BizGenAppSettings()
    val repository = replaceServiceInApp<BizGenAppSettingsRepository>(disposable)
    every { repository.settings() } returns settings
    replaceServiceInApp<NotificationService>(mockk(relaxed = true), disposable)
    check(ApplicationManager.getApplication().isHeadlessEnvironment) { "Тесту нужен изолированный буфер IDE" }
    // У getContents и setContents разная допустимость null, поэтому свойство доступно только для чтения.
    @Suppress("UsePropertyAccessSyntax")
    CopyPasteManager.getInstance().setContents(StringSelection("маркер"))
    panel = configurable.createComponent()
    val factory = EditorFactory.getInstance()
    editor = factory.createEditor(factory.createDocument(""), projectFixture.get())
  }

  @AfterEach
  fun closeSettings() {
    if (::editor.isInitialized) EditorFactory.getInstance().releaseEditor(editor)
    configurable.disposeUIResources()
  }

  @ParameterizedTest
  @ValueSource(strings = ["\"", "'", ""])
  @DisplayName("UUID с выбранным обрамлением")
  fun uuidPreview(quote: String) {
    val uuid = UUID.fromString("123e4567-e89b-42d3-a456-426614174000")
    checkInsertion(GeneratorResultWithEscape(uuid), quote, "$quote$uuid$quote")
  }

  @ParameterizedTest
  @ValueSource(strings = ["\"", "'", ""])
  @DisplayName("ОКТМО-8 Барнаула сохраняет ведущий ноль в буфере и редакторе")
  fun oktmo8Preview(quote: String) {
    val code = "01701000"
    checkInsertion(GeneratorResultWithEscape(code), quote, "$quote$code$quote")
  }

  @ParameterizedTest
  @ValueSource(strings = ["\"", "'", ""])
  @DisplayName("ОКТМО-11 Барнаула сохраняет ведущий ноль в буфере и редакторе")
  fun oktmo11Preview(quote: String) {
    val code = "01701000001"
    checkInsertion(GeneratorResultWithEscape(code), quote, "$quote$code$quote")
  }

  @ParameterizedTest
  @ValueSource(strings = ["\"", "'", ""])
  @DisplayName("страна в виде комментария или строки")
  fun countryPreview(quote: String) {
    val country = "Country(code=004, alpha2Code=AF, alpha3Code=AFG, name=АФГАНИСТАН, engName=AFGHANISTAN)"
    val comment = "/*\ncode = 004\nname = АФГАНИСТАН\nengName = AFGHANISTAN\nalpha2Code = AF\nalpha3Code = AFG\n*/"
    checkInsertion(GeneratorResult(country, comment), quote, if (quote == "\"") comment else "$quote$country$quote")
  }

  @ParameterizedTest
  @ValueSource(strings = ["\"", "'", ""])
  @DisplayName("адрес с внутренними кавычками и переводами строк")
  fun addressPreview(quote: String) {
    val address = "Address(zipCode=101000, city=MOSCOW)"
    val comment = "/*\nzipCode = \"101000\"\ncity = \"MOSCOW\"\n*/"
    checkInsertion(GeneratorResult(address, comment), quote, if (quote == "\"") comment else "$quote$address$quote")
  }

  @Test
  @DisplayName("повтор значения допустим и только Generate и выбор вызывают генератор")
  fun regenerateExample() {
    var calls = 0
    val first = action {
      calls++
      GeneratorResultWithEscape(if (calls == 1) "первый" else "новый")
    }
    select(first)
    selectQuote("'")
    assertEquals(1, calls)
    checkPreview("'первый'", "первый")
    val generate = UIUtil.findComponentsOfType(panel, InplaceButton::class.java).single { it.toolTipText == "Generate" }
    generate.doClick()
    assertEquals(2, calls)
    checkPreview("'новый'", "новый")
    generate.doClick()
    assertEquals(3, calls)
    checkPreview("'новый'", "новый")
    select(action {
      calls++
      GeneratorResultWithEscape("другой")
    })
    assertEquals(4, calls)
    checkPreview("'другой'", "другой")
  }

  @Test
  @DisplayName("просмотр не трогает буфер и действие генерирует отдельный результат")
  fun independentInsertion() {
    val values = listOf("пример", "вставка").iterator()
    val action = action { GeneratorResultWithEscape(values.next()) }
    select(action)
    assertEquals("маркер", clipboard)
    selectQuote("'")
    checkPreview("'пример'", "пример")
    assertEquals("маркер", clipboard)
    assertEquals("'вставка'", insert(action))
    assertEquals("вставка", clipboard)
  }

  private fun <T : Any> checkInsertion(result: GeneratorResult<T>, quote: String, expected: String) {
    selectQuote(quote)
    val action = action { result }
    select(action)
    assertEquals(expected, insert(action))
    checkPreview(expected, result.toClipboard.toString())
    assertEquals(result.toClipboard.toString(), clipboard)
  }

  private fun checkPreview(expected: String, raw: String) {
    val text = previewText
    assertEquals(expected, text.substringAfter("Вставляемый текст в редактор:\n").substringBefore("\n\n"))
    assertEquals("Общая длина вставляемого текста: ${expected.length}", text.lineSequence().first())
    assertEquals(raw, text.substringAfterLast(":\n"))
  }

  private fun selectQuote(quote: String) {
    val label = when (quote) {
      "\"" -> "Двойные кавычки (\")"
      "'" -> "Одинарные кавычки (')"
      else -> "Без обрамления"
    }
    UIUtil.findComponentsOfType(panel, JRadioButton::class.java).single { it.text == label }.doClick(0)
  }

  private fun select(action: BaseGeneratorAction<*>) {
    BizGenSelectedActionEvent.publish(action)
    dispatchAllInvocationEventsInIdeEventQueue()
  }

  private fun insert(action: BaseGeneratorAction<*>): String {
    val context = SimpleDataContext.builder()
      .add(CommonDataKeys.EDITOR, editor)
      .add(CommonDataKeys.PROJECT, projectFixture.get())
      .build()
    action.actionPerformed(TestActionEvent.createTestEvent(action, context))
    dispatchAllInvocationEventsInIdeEventQueue()
    return editor.document.text
  }

  private fun <T : Any> action(next: () -> GeneratorResult<T>) = object : BaseGeneratorAction<T>(
    "preview", "Пример", object : Generator<T> {
      override val uniqueDistance = 1
      override fun generate() = next()
    }, GeneratorCategory.TECHNICAL, "Проверка вставки", "пример"
  ) {}
}
