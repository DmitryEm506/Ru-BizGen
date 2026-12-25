package ru.eda.plgn.bizgen.plugin.actions

import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.command.undo.UndoManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.testFramework.PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue
import com.intellij.testFramework.TestActionEvent
import com.intellij.testFramework.junit5.TestDisposable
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
import ru.eda.plgn.bizgen.core.generator.GeneratorResultAsIs
import ru.eda.plgn.bizgen.core.generator.GeneratorResultWithEscape
import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.plugin.BaseIdeaTest
import ru.eda.plgn.bizgen.plugin.notification.NotificationCtx
import ru.eda.plgn.bizgen.plugin.notification.NotificationService
import ru.eda.plgn.bizgen.plugin.notification.NotificationServiceImpl
import ru.eda.plgn.bizgen.plugin.notification.recordNotifications
import ru.eda.plgn.bizgen.plugin.settings.BizGenAppSettingsRepository
import ru.eda.plgn.bizgen.plugin.settings.model.BizGenAppSettings
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection

/**
 * Интеграционные тесты для [BaseGeneratorAction].
 *
 * @author Dmitry_Emelyanenko
 */
internal class BaseGeneratorActionTest : BaseIdeaTest(openProject = true) {
  private lateinit var editor: Editor
  private val project get() = projectFixture.get()
  private val settings by lazy { BizGenAppSettings() }
  private val documentsAtCopy = mutableListOf<String>()
  private val notifications = FakeNotification()
  private val clipboard: String? get() = CopyPasteManager.getInstance().getContents(DataFlavor.stringFlavor)
  private val uuid = "123e4567-e89b-42d3-a456-426614174000"

  @BeforeEach
  fun prepare(@TestDisposable disposable: Disposable) {
    suppressVueLspUncaughtExceptions()
    val repository = replaceServiceInApp<BizGenAppSettingsRepository>(disposable)
    every { repository.settings() } returns settings
    replaceServiceInApp<NotificationService>(notifications, disposable)
    check(ApplicationManager.getApplication().isHeadlessEnvironment) { "Тесту нужен изолированный буфер IDE" }
    val manager = CopyPasteManager.getInstance()
    @Suppress("UsePropertyAccessSyntax")
    manager.setContents(StringSelection("маркер"))
    val factory = EditorFactory.getInstance()
    val document = factory.createDocument("ABCD")
    editor = factory.createEditor(document, project)
    manager.addContentChangedListener({ _, _ -> documentsAtCopy.add(document.text) }, disposable)
  }

  @AfterEach
  fun releaseEditor() {
    if (::editor.isInitialized) EditorFactory.getInstance().releaseEditor(editor)
  }

  @ParameterizedTest
  @ValueSource(booleans = [false, true])
  @DisplayName("Замена выделения в любом направлении")
  fun replaceSelection(backward: Boolean) {
    val caret = editor.caretModel.primaryCaret
    caret.moveToOffset(if (backward) 1 else 3)
    if (backward) caret.setSelection(3, 1) else caret.setSelection(1, 3)

    callAction(action = action { GeneratorResultAsIs("X") })

    assertEquals("AXD", editor.document.text)
    assertEquals(false, caret.hasSelection())
    assertEquals(2, caret.offset)
  }

  @Test
  @DisplayName("Вставка без выделения оставляет каретку за кавычками")
  fun insertAtCaret() {
    setText("AB")
    editor.caretModel.moveToOffset(1)
    callAction(action = action { GeneratorResultWithEscape("X") })
    assertEquals("A\"X\"B", editor.document.text)
    assertEquals(4, editor.caretModel.offset)
  }

  @ParameterizedTest
  @ValueSource(booleans = [false, true])
  @DisplayName("Одна генерация и один Undo независимо от основной каретки")
  fun undoAllCarets(primarySelection: Boolean) {
    prepareCarets(primarySelection)
    var calls = 0
    callAction(action = action {
      calls++
      GeneratorResultAsIs("XYZ")
    })
    assertEquals(1, calls)
    assertEquals("AXYZD-EXYZF", editor.document.text)
    assertEquals(listOf(4, 10), editor.caretModel.allCarets.map { it.offset })
    assertEquals(false, editor.caretModel.allCarets.any { it.hasSelection() })
    undo()
    assertEquals("ABCD-EF", editor.document.text)
  }

  @Test
  @DisplayName("Один Undo возвращает заменённый фрагмент")
  fun undoReplacement() {
    editor.selectionModel.setSelection(1, 3)
    callAction(action = action { GeneratorResultAsIs("X") })
    assertEquals("AXD", editor.document.text)
    undo()
    assertEquals("ABCD", editor.document.text)
  }

  @Test
  @DisplayName("Копирование и уведомление выполняются один раз после обеих вставок")
  fun copyAfterInsertion() {
    settings.notificationMode = BizGenAppSettings.BizGenNotificationMode.HINT
    prepareCarets()
    val result = GeneratorResultWithEscape(uuid)
    callAction(action = action { result })
    val expected = "A\"$uuid\"D-E\"$uuid\"F"
    assertEquals(listOf(expected), documentsAtCopy)
    assertEquals(expected, editor.document.text)
    assertEquals(uuid, clipboard)
    assertEquals(result, notifications.received.single().result)
  }

  @Test
  @DisplayName("Заголовок уведомления следует за именем действия при переименовании и сбросе")
  fun notificationName() {
    val generator = action { GeneratorResultWithEscape(uuid) }
    for (name in listOf(generator.name, "Код заявки", generator.name, " ")) {
      generator.templatePresentation.text = name
      callAction(action = generator)
    }
    assertEquals(
      listOf("Проверка", "Код заявки", "Проверка", "Проверка").map { NotificationCtx.ActionInfo("test", it) },
      notifications.received.map { it.actionInfo },
    )
  }

  @Test
  @DisplayName("BELL передаёт полный адрес один раз после вставки в две позиции")
  fun bellForAllCarets(@TestDisposable disposable: Disposable) {
    settings.notificationMode = BizGenAppSettings.BizGenNotificationMode.BELL
    replaceServiceInApp<NotificationService>(NotificationServiceImpl(), disposable)
    val events = project.messageBus.recordNotifications(disposable)
    val address = "123456, Московская область, городской округ Балашиха, город Балашиха, улица Солнечная, дом 12, корпус 4, квартира 25"
    prepareCarets()
    callAction(action = action { GeneratorResultWithEscape(address) })
    assertEquals("A\"$address\"D-E\"$address\"F", editor.document.text)
    assertEquals(address, clipboard)
    assertEquals("$address добавлен в буфер", events.single().content)
  }

  @Test
  @DisplayName("Отключённое копирование сохраняет маркер при успешной вставке")
  fun clipboardDisabled() {
    settings.notificationMode = BizGenAppSettings.BizGenNotificationMode.BELL
    settings.insToClipboard = false
    setText("")
    callAction(action = action { GeneratorResultWithEscape(uuid) })
    assertEquals("\"$uuid\"", editor.document.text)
    assertNoCopy()
  }

  @ParameterizedTest
  @ValueSource(booleans = [false, true])
  @DisplayName("Закрытие исходного редактора до записи не затрагивает другой документ")
  fun closedEditor(duringGeneration: Boolean) {
    val factory = EditorFactory.getInstance()
    val original = factory.createDocument("исходный")
    val source = factory.createEditor(original, project)
    try {
      if (!duringGeneration) factory.releaseEditor(source)
      callAction(editor = source, action = action {
        check(duringGeneration) { "Генератор вызван для уже закрытого редактора" }
        factory.releaseEditor(source)
        GeneratorResultAsIs("X")
      })
      assertEquals("исходный", original.text)
      assertEquals("ABCD", editor.document.text)
      assertNoCopy()
    } finally {
      if (!source.isDisposed) factory.releaseEditor(source)
    }
  }

  @Test
  @DisplayName("Режим просмотра сохраняет выделение и буфер")
  fun viewer() {
    val factory = EditorFactory.getInstance()
    val viewer = factory.createViewer(factory.createDocument("ABCD"), project)
    try {
      assertSelectionPreserved(viewer)
    } finally {
      factory.releaseEditor(viewer)
    }
  }

  @Test
  @DisplayName("Документ только для чтения сохраняет выделение и буфер")
  fun readOnlyDocument() {
    settings.notificationMode = BizGenAppSettings.BizGenNotificationMode.BELL
    editor.document.setReadOnly(true)
    try {
      assertSelectionPreserved(editor)
    } finally {
      editor.document.setReadOnly(false)
    }
  }

  @ParameterizedTest
  @ValueSource(booleans = [false, true])
  @DisplayName("Защита левой позиции исключает частичную вставку справа")
  fun guardedPosition(selection: Boolean) {
    prepareCarets()
    val left = editor.caretModel.allCarets.first()
    if (!selection) {
      left.removeSelection()
      left.moveToOffset(2)
    }
    fun positions() = editor.caretModel.allCarets.map { Triple(it.offset, it.selectionStart, it.selectionEnd) }
    val before = positions()
    val guard = editor.document.createGuardedBlock(1, 3)
    try {
      callAction()
      assertEquals("ABCD-EF", editor.document.text)
      assertEquals(before, positions())
      assertNoCopy()
    } finally {
      editor.document.removeGuardedBlock(guard)
    }
  }

  @Test
  @DisplayName("Без редактора действие пропускается")
  fun missingEditor() {
    callAction(editor = null)
    assertEquals("ABCD", editor.document.text)
    assertNoCopy()
  }

  @Test
  @DisplayName("Без проекта действие пропускается")
  fun missingProject() {
    callAction(project = null)
    assertEquals("ABCD", editor.document.text)
    assertNoCopy()
  }

  @ParameterizedTest
  @ValueSource(booleans = [false, true])
  @DisplayName("Проект закрыт во время генерации")
  fun closedProject(disposed: Boolean) {
    var open = true
    val closingProject = mockk<Project>()
    every { closingProject.isOpen } answers { open }
    every { closingProject.isDisposed } answers { disposed && !open }
    callAction(project = closingProject, action = action {
      open = false
      GeneratorResultAsIs("X")
    })
    assertEquals(false, open)
    assertEquals("ABCD", editor.document.text)
    assertNoCopy()
  }

  @ParameterizedTest
  @ValueSource(strings = ["", " \t\n"])
  @DisplayName("Пустой и пробельный текст не удаляют выделение")
  fun blankResult(text: String) {
    assertSelectionPreserved(editor, if (text.isEmpty()) TestGeneratorEmptyAction else action { GeneratorResultAsIs(text) })
  }

  private fun assertSelectionPreserved(target: Editor, generator: BaseGeneratorAction<String> = TestGeneratorAction) {
    target.caretModel.moveToOffset(3)
    target.selectionModel.setSelection(1, 3)
    callAction(editor = target, action = generator)
    assertEquals("ABCD", target.document.text)
    assertEquals(1, target.selectionModel.selectionStart)
    assertEquals(3, target.selectionModel.selectionEnd)
    assertEquals(3, target.caretModel.offset)
    assertNoCopy()
  }

  private fun assertNoCopy() {
    assertEquals(0, documentsAtCopy.size)
    assertEquals("маркер", clipboard)
    assertEquals(0, notifications.received.size)
  }

  private fun setText(text: String) {
    WriteCommandAction.runWriteCommandAction(project) {
      editor.document.replaceString(0, editor.document.textLength, text)
    }
  }

  private fun prepareCarets(primarySelection: Boolean = false) {
    setText("ABCD-EF")
    val model = editor.caretModel
    model.moveToOffset(if (primarySelection) 6 else 3)
    val added = checkNotNull(model.addCaret(editor.offsetToVisualPosition(if (primarySelection) 3 else 6)))
    assertEquals(true, added.isValid)
    model.allCarets.first().setSelection(1, 3)
    assertEquals(primarySelection, model.primaryCaret.hasSelection())
  }

  private fun undo() {
    val fileEditor = TextEditorProvider.getInstance().getTextEditor(editor)
    val manager = UndoManager.getInstance(project)
    assertEquals(true, manager.isUndoAvailable(fileEditor))
    manager.undo(fileEditor)
  }

  private fun action(next: () -> GeneratorResult<String>) = object : BaseGeneratorAction<String>(
    "test", "Проверка", object : Generator<String> {
      override val uniqueDistance = 1
      override fun generate() = next()
    }, GeneratorCategory.TECHNICAL, "Проверка вставки", "X"
  ) {}

  private fun callAction(
    editor: Editor? = this.editor,
    project: Project? = this.project,
    action: BaseGeneratorAction<String> = TestGeneratorAction,
  ) {
    val context = SimpleDataContext.builder()
      .add(CommonDataKeys.EDITOR, editor)
      .add(CommonDataKeys.PROJECT, project)
      .build()

    action.actionPerformed(TestActionEvent.createTestEvent(action, context))
    dispatchAllInvocationEventsInIdeEventQueue()
  }

  private class FakeNotification : NotificationService {
    val received = mutableListOf<NotificationCtx<*>>()

    override fun sendNotification(ctx: NotificationCtx<*>) {
      received.add(ctx)
    }
  }
}
