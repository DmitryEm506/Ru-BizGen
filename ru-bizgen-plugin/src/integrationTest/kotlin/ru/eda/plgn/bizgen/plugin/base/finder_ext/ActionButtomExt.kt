package ru.eda.plgn.bizgen.plugin.base.finder_ext

import com.intellij.driver.sdk.ui.Finder
import com.intellij.driver.sdk.ui.components.elements.actionButton
import com.intellij.driver.sdk.ui.shouldBe

/** После выбора строки ждёт обновления доступности действия и запускает его на EDT. */
fun Finder.actionButtonByAccessibleNameAndPerform(accessibleName: String) {
  val button = actionButton { and(byClass("ActionButton"), byAccessibleName(accessibleName)) }
  button.shouldBe("Действие $accessibleName доступно") { component.isEnabled() }
  button.performAction()
}
