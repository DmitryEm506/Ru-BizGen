package ru.eda.plgn.bizgen.plugin.base.finder_ext

import com.intellij.driver.client.Remote
import com.intellij.driver.model.OnDispatcher
import com.intellij.driver.sdk.ui.components.UiComponent
import com.intellij.driver.sdk.ui.components.elements.JListUiComponent
import com.intellij.driver.sdk.ui.remote.Component
import com.intellij.driver.sdk.waitFor
import java.awt.event.MouseEvent
import kotlin.time.Duration.Companion.seconds

/** Нажимает кнопку в окне тестовой IDE независимо от положения системного указателя. */
internal fun UiComponent.clickOnEdt() {
  val button = driver.cast(component, SettingsButton::class)
  driver.withContext(OnDispatcher.EDT) { button.doClick() }
}

/** Передаёт нажатие на флажок штатному обработчику списка генераторов. */
internal fun JListUiComponent.toggleCheckbox(index: Int) {
  val rows = driver.cast(component, GeneratorRows::class)
  val bounds = getCellBounds(index)
  driver.withContext(OnDispatcher.EDT) {
    for (id in listOf(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED)) {
      val event = driver.new(
        ListMouseEvent::class, component, id, System.currentTimeMillis(), 0,
        bounds.x + 10, bounds.y + bounds.height / 2, 1, false, MouseEvent.BUTTON1,
      )
      rows.dispatchEvent(event)
    }
  }
}

/** Выбирает строку в Swing и ожидает обновления выделения. */
internal fun JListUiComponent.selectRow(index: Int) {
  val rows = driver.cast(component, GeneratorRows::class)
  driver.withContext(OnDispatcher.EDT) { rows.setSelectedIndex(index) }
  waitFor("Выбрана строка $index", 15.seconds) { listComponent.isSelectedIndex(index) }
}

/** Подтверждает выбор в открытом меню тем же обработчиком, что и клавиша Enter. */
internal fun JListUiComponent.chooseGenerator(index: Int) {
  require(index >= 0) { "Выбранного генератора нет в меню" }
  selectRow(index)
  val list = component
  driver.withContext(OnDispatcher.EDT) {
    val container = driver.utility(PopupContainer::class).getPopupContainerFor(list)
    container.handleSelect(true)
  }
}

/** Выбор строки через Swing сохраняет выделение при переходе на панель инструментов. */
@Remote("javax.swing.JList")
internal interface GeneratorRows {
  /** Выбирает строку с указанным индексом. */
  fun setSelectedIndex(index: Int)

  /** Передаёт событие обработчику списка. */
  fun dispatchEvent(event: ListMouseEvent)
}

/** Событие мыши в координатах списка. */
@Remote("java.awt.event.MouseEvent")
internal interface ListMouseEvent

/** Находит открытое меню по его списку. */
@Remote("com.intellij.openapi.ui.popup.util.PopupUtil")
internal interface PopupContainer {
  /** Контейнер списка действий Ru BizGen. */
  fun getPopupContainerFor(component: Component): GeneratorMenu
}

/** Меню действий IntelliJ Platform. */
@Remote("com.intellij.openapi.ui.popup.ListPopup")
internal interface GeneratorMenu {
  /** Подтверждает выбор тем же обработчиком, что и Enter. */
  fun handleSelect(handleFinalChoices: Boolean)
}

/** Нажатие кнопки формы на EDT. */
@Remote("javax.swing.AbstractButton")
internal interface SettingsButton {
  /** Вызывает обычные обработчики кнопки. */
  fun doClick()
}
