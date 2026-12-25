package ru.eda.plgn.bizgen.plugin.actions

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import ru.eda.plgn.bizgen.core.generator.Generator
import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.core.generator_info.GeneratorCategory
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfo
import ru.eda.plgn.bizgen.plugin.clipboard.BizGenClipboardSettingsServiceView
import ru.eda.plgn.bizgen.plugin.di.getBizGenService
import ru.eda.plgn.bizgen.plugin.escapechar.editorText
import ru.eda.plgn.bizgen.plugin.notification.NotificationCtx
import ru.eda.plgn.bizgen.plugin.notification.NotificationService
import java.awt.datatransfer.StringSelection

/**
 * Абстрактная обертка над стандартным действием ([AnAction]).
 *
 * @param id идентификатор генератора. **Должен быть уникальным среди всех генераторов.**
 * @param name имя действия
 */
abstract class GeneratorAnAction(open val id: String, name: String) : AnAction(name)

/**
 * Базовая реализация применения действия.
 *
 * @param T тип генерируемого значения
 * @property id идентификатор действия
 * @property name название действия
 * @property generator генератор
 * @property category категория генератора
 * @property detailedDescription расширенное описание
 * @property example стабильный пример
 */
abstract class BaseGeneratorAction<T : Any>(
  override val id: String,
  override val name: String,
  override val generator: Generator<T>,
  override val category: GeneratorCategory,
  override val detailedDescription: String,
  override val example: String,
) : GeneratorInfo<T>, GeneratorAnAction(id, name) {

  /**
   * Запускает выполнение логики действия.
   *
   * @param event действие
   */
  override fun actionPerformed(event: AnActionEvent) {
    val editor = event.getData(CommonDataKeys.EDITOR) ?: return
    val project = event.getData(CommonDataKeys.PROJECT) ?: return

    if (!canInsert(project, editor)) return

    val result = generator.generate()
    val text = result.editorText()
    if (text.isBlank() || project.isDisposed || !project.isOpen) return

    // В русском названии команды с заглавной буквы пишется только первое слово и имя плагина.
    @Suppress("DialogTitleCapitalization")
    val inserted = WriteCommandAction.writeCommandAction(project)
      .withName("Вставить данные Ru BizGen")
      .compute<Boolean?, RuntimeException> {
        canInsert(project, editor) && insertAtCarets(editor, text)
      }

    if (inserted == true && getBizGenService<BizGenClipboardSettingsServiceView>().needToIns()) {
      @Suppress("UsePropertyAccessSyntax")
      CopyPasteManager.getInstance().setContents(StringSelection(result.toClipboard.toString()))
      getBizGenService<NotificationService>().sendNotification(configureNotifCtx(result, editor))
    }
  }

  private fun canInsert(project: Project, editor: Editor): Boolean =
    !project.isDisposed && project.isOpen && !editor.isDisposed && !editor.isViewer && editor.document.isWritable

  private fun insertAtCarets(editor: Editor, text: String): Boolean {
    val document = editor.document
    val model = editor.caretModel
    // Проверяем все позиции до первой правки, чтобы не оставить частичную вставку.
    if (model.allCarets.any { document.getRangeGuard(it.selectionStart, it.selectionEnd) != null }) return false

    model.runForEachCaret({ caret ->
      val start = caret.selectionStart
      document.replaceString(start, caret.selectionEnd, text)
      caret.removeSelection()
      caret.moveToOffset(start + text.length)
    }, true)
    return true
  }

  private fun configureNotifCtx(result: GeneratorResult<T>, editor: Editor): NotificationCtx<T> {
    return NotificationCtx(
      actionInfo = NotificationCtx.ActionInfo(
        id = this.id,
        name = templatePresentation.text?.takeIf { it.isNotBlank() } ?: name,
      ),
      editor = editor,
      result = result,
    )
  }
}
