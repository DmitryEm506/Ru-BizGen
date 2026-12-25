package ru.eda.plgn.bizgen.plugin.settings

import com.intellij.driver.client.Remote
import com.intellij.driver.model.OnDispatcher
import com.intellij.driver.sdk.ui.components.UiComponent
import com.intellij.driver.sdk.ui.components.common.IdeaFrameUI
import com.intellij.driver.sdk.ui.components.common.ideFrame
import com.intellij.driver.sdk.ui.components.settings.SettingsDialogUiComponent
import com.intellij.driver.sdk.ui.components.settings.settingsDialog
import com.intellij.driver.sdk.ui.shouldBe
import com.intellij.driver.sdk.waitNotNull
import com.intellij.ide.starter.models.IDEStartResult
import ru.eda.plgn.bizgen.plugin.base.BaseUIIntegrationTest
import java.nio.file.Path

/** Выбирает страницу по имени в дереве, независимо от прокрутки и положения мыши. */
internal fun SettingsDialogUiComponent.openRuBizGenSettings() = openSettingsPage("Tools", "Ru BizGen")

/** Выбирает страницу по разделу и заголовку. */
internal fun SettingsDialogUiComponent.openSettingsPage(section: String, title: String) {
  if (!isFocused()) toFront()
  shouldBe("Окно настроек получило фокус") { isFocused() }
  settingsTree.expandPath(section)
  val page = waitNotNull("В разделе $section доступна страница $title") {
    settingsTree.findExpandedPath(section, title, fullMatch = true)
  }
  val tree = driver.cast(settingsTree.component, SettingsTreeRef::class)
  driver.withContext(OnDispatcher.EDT) { tree.setSelectionRow(page.row) }
}

/** В Driver SDK 261 выбор строки дерева по индексу доступен через Swing. */
@Remote("javax.swing.JTree")
internal interface SettingsTreeRef {
  fun setSelectionRow(row: Int)
}

/**
 * Абстракция для тестирования настроек плагина.
 *
 * @author Dmitry_Emelyanenko
 */
abstract class RuBizGenSettingsUITest : BaseUIIntegrationTest() {

  protected fun workWithRuBizGenSettings(testName: String, projectDir: Path, contentAction: UiComponent.() -> Unit): IDEStartResult {
    return runIdea(testName, projectDir) {
      ideFrame {
        openSettingsDialog()
        settingsDialog {
          openRuBizGenSettings()
          content(contentAction)
        }
      }
    }
  }

  /**
   * Вариант [workWithRuBizGenSettings] для многошаговых тестов, в которых требуется
   * покидать scope `content { }` (например, для взаимодействия с модальными диалогами
   * переименования/сброса) и возвращаться к `settingsDialog { content { } }`.
   *
   * После открытия Settings и навигации к `Tools → Ru BizGen` управление передаётся
   * в [block] в scope [IdeaFrameUI], где тест может свободно чередовать
   * `settingsDialog { content { } }` и `dialog { }`.
   *
   * @param testName имя тест-кейса
   * @param projectDir директория проекта
   * @param block бизнес-логика теста в scope [IdeaFrameUI]
   * @return результат запуска IDE
   */
  protected fun workWithRuBizGenSettingsMultiStep(
    testName: String, projectDir: Path, block: IdeaFrameUI.() -> Unit
  ): IDEStartResult {
    return runIdea(testName, projectDir) {
      ideFrame {
        openSettingsDialog()
        settingsDialog {
          openRuBizGenSettings()
        }
        block()
      }
    }
  }
}
