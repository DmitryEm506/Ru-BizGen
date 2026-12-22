package ru.eda.plgn.bizgen.plugin.settings

import com.intellij.driver.client.Remote
import com.intellij.driver.model.OnDispatcher
import com.intellij.driver.sdk.ui.components.UiComponent
import com.intellij.driver.sdk.ui.components.common.editor
import com.intellij.driver.sdk.ui.components.elements.list
import com.intellij.driver.sdk.ui.present
import com.intellij.driver.sdk.ui.shouldBe
import com.intellij.driver.sdk.waitNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import ru.eda.plgn.bizgen.plugin.base.finder_ext.inplaceButtonByAccessibleName
import ru.eda.plgn.bizgen.plugin.base.finder_ext.radioButtonByVisibleText
import java.nio.file.Path
import javax.swing.JList
import kotlin.time.Duration.Companion.seconds

/**
 * UI integration-тесты для [ru.eda.plgn.bizgen.plugin.ui.ActionResultPreviewComponent].
 *
 * Тестирует компонент предпросмотра результата генератора в Settings → Tools → Ru BizGen через Driver SDK:
 * - отображение элементов preview (actionIdLabel, uniqueDistanceLabel, previewEditor, Generate button);
 * - выбор генератора → публикация [ru.eda.plgn.bizgen.plugin.actions.BizGenSelectedActionEvent] → рендер результата в `EditorEx`;
 * - выбор генератора → обновление `uniqueDistanceLabel` значением `uniqueDistance` генератора;
 * - нажатие кнопки "Generate" → повторный рендер preview.
 *
 * Компонент `ActionResultPreviewComponent` находится в той же панели настроек, что и
 * [ru.eda.plgn.bizgen.plugin.ui.AppActionsSettingComponent], поэтому выбор генератора в списке
 * (clickItemAtIndex) триггерит публикацию события, которое обрабатывается preview-компонентом.
 *
 * `dispose()` компонента (`= Unit`) и освобождение `previewEditor` через `Disposer` неявно верифицируются каждым тестом — при закрытии IDE
 * `disposeUIResources` → `Disposer.dispose` → `releaseEditor`. Отдельный UI-сценарий для `dispose` не требуется.
 *
 * @author Dmitry_Emelyanenko
 */
internal class ActionResultPreviewComponentUITest : RuBizGenSettingsUITest() {

  @Test
  internal fun `Should Driver UI - display preview component elements in settings`(@TempDir projectDir: Path) {
    workWithRuBizGenSettings("previewSmoke", projectDir) {
      // "Дистанция уникальности" — label над uniqueDistanceLabel
      waitOneText("Distance label should be present", 15.seconds) { it.text == "Дистанция уникальности" }

      // actionIdLabel — иное состояние "ActionID:" (префикс без id)
      waitOneText("ActionID label should be present initially", 15.seconds) { it.text.startsWith("ActionID") }

      // previewEditor — начальный placeholder-текст
      waitOneText("Editor should show initial placeholder text", 15.seconds) { it.text == "Выберите генератор" }

      // Generate button (InplaceButton) присутствует
      val generateButton = inplaceButtonByAccessibleName("Generate")
      generateButton.shouldBe("Generate button should be present in preview", present)
    }
  }

  @Test
  internal fun `Should Driver UI - render preview in editor after selecting generator`(@TempDir projectDir: Path) {
    workWithRuBizGenSettings("previewRender", projectDir) {
      val actionList = list { byType(JList::class.java) }

      actionList.clickItemAtIndex(0)

      // previewEditor рендерит результат: фиксированный префикс "Общая длина вставляемого текста"
      waitOneContainsText(
        "Общая длина вставляемого текста",
        "Preview editor should render result text after selecting generator",
        timeout = 15.seconds,
      )
      // секция toEditor
      waitOneContainsText(
        "Вставляемый текст в редактор:",
        "Preview editor should contain 'toEditor' section after selecting generator",
        timeout = 15.seconds,
      )
    }
  }

  @Test
  internal fun `Should Driver UI - update uniqueDistanceLabel after selecting generator`(@TempDir projectDir: Path) {
    workWithRuBizGenSettings("uniqueDistanceLabel", projectDir) {
      val actionList = list { byType(JList::class.java) }

      // До выбора генератора uniqueDistanceLabel пуст, отдельных числовых текстов быть не должно
      val numericTextsBefore = getAllTexts { it.text.matches(Regex("\\d+")) }
      assertTrue(
        numericTextsBefore.isEmpty(),
        "No standalone numeric text should be present before selecting a generator"
      )

      actionList.clickItemAtIndex(0)

      // После выбора uniqueDistanceLabel отображает uniqueDistance генератора (число)
      waitAnyTexts(
        "uniqueDistanceLabel should show numeric distance after selecting generator",
        15.seconds,
      ) { uiText -> uiText.text.matches(Regex("\\d+")) }
    }
  }

  @Test
  @DisplayName("Обрамление до выбора генератора и после повторной генерации")
  internal fun changePreviewMode(@TempDir projectDir: Path) {
    workWithRuBizGenSettings("generateRefresh", projectDir) {
      val actionList = list { byType(JList::class.java) }
      selectMode("Без обрамления")
      editor().shouldBe("До выбора генератора остаётся приглашение") { text == "Выберите генератор" }
      val generators = driver.cast(actionList.component, PreviewListRef::class)
      driver.withContext(OnDispatcher.EDT) { generators.setSelectedIndex(0) }
      actionList.shouldBe("Выбран UUID") { isSelectedIndex(0) }
      val uuid = waitForPreview("", UUID_PATTERN)

      val sameUuid = Regex(Regex.escape(uuid))
      selectMode("Двойные кавычки (\")")
      waitForPreview("\"", sameUuid)
      selectMode("Одинарные кавычки (')")
      waitForPreview("'", sameUuid)
      selectMode("Без обрамления")
      waitForPreview("", sameUuid)
      selectMode("Двойные кавычки (\")")
      waitForPreview("\"", sameUuid)

      selectMode("Одинарные кавычки (')")
      waitForPreview("'", sameUuid)
      val generate = driver.cast(inplaceButtonByAccessibleName("Generate").component, GenerateButtonRef::class)
      driver.withContext(OnDispatcher.EDT) { generate.doClick() }
      waitForPreview("'", UUID_PATTERN)
      driver.withContext(OnDispatcher.EDT) { generators.setSelectedIndex(1) }
      actionList.shouldBe("Выбран расчётный счёт") { isSelectedIndex(1) }
      waitForPreview("'", Regex("[0-9]{20}"))
    }
  }

  private fun UiComponent.selectMode(label: String) {
    radioButtonByVisibleText(label).apply {
      val button = driver.cast(component, PreviewRadioButtonRef::class)
      driver.withContext(OnDispatcher.EDT) { button.doClick() }
      shouldBe("Выбран режим $label") { isSelected }
    }
  }

  private fun UiComponent.waitForPreview(quote: String, pattern: Regex): String {
    val preview = editor()
    return waitNotNull("Текст вставки, длина и значение для буфера согласованы ($pattern, '$quote')", 15.seconds) {
      val text = preview.text
      val raw = text.substringAfterLast(":\n")
      val expected = "$quote$raw$quote"
      raw.takeIf {
        pattern.matches(it) &&
          text.startsWith("Общая длина вставляемого текста: ${expected.length}\n") &&
          text.contains("Вставляемый текст в редактор:\n$expected\n\n")
      }
    }
  }

  private companion object {
    val UUID_PATTERN = Regex("[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}")
  }
}

/** Выбор в списке генераторов через Swing вызывает штатный слушатель выделения. */
@Remote("javax.swing.JList")
internal interface PreviewListRef {
  fun setSelectedIndex(index: Int)
}

/** Нажатие переключателя в тестовой IDE без перемещения системного указателя. */
@Remote("javax.swing.JRadioButton")
internal interface PreviewRadioButtonRef {
  fun doClick()
}

/** Нажатие Generate через обработчик кнопки предпросмотра. */
@Remote("com.intellij.ui.InplaceButton")
internal interface GenerateButtonRef {
  fun doClick()
}
