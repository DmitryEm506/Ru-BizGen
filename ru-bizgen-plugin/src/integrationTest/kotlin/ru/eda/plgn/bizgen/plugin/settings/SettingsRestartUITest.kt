package ru.eda.plgn.bizgen.plugin.settings

import com.intellij.driver.client.Remote
import com.intellij.driver.client.service
import com.intellij.driver.sdk.FileEditorManager
import com.intellij.driver.sdk.VirtualFile
import com.intellij.driver.sdk.invokeAction
import com.intellij.driver.sdk.openEditor
import com.intellij.driver.sdk.singleProject
import com.intellij.driver.sdk.ui.components.UiComponent
import com.intellij.driver.sdk.ui.components.common.IdeaFrameUI
import com.intellij.driver.sdk.ui.components.common.ideFrame
import com.intellij.driver.sdk.ui.components.common.notificationsToolWindow
import com.intellij.driver.sdk.ui.components.elements.button
import com.intellij.driver.sdk.ui.components.elements.checkBox
import com.intellij.driver.sdk.ui.components.elements.dialog
import com.intellij.driver.sdk.ui.components.elements.list
import com.intellij.driver.sdk.ui.components.elements.popup
import com.intellij.driver.sdk.ui.components.elements.textField
import com.intellij.driver.sdk.ui.components.elements.waitForNoOpenedDialogs
import com.intellij.driver.sdk.ui.components.elements.waitSelected
import com.intellij.driver.sdk.ui.components.settings.settingsDialog
import com.intellij.driver.sdk.ui.copyToClipboard
import com.intellij.driver.sdk.ui.getClipboardText
import com.intellij.driver.sdk.ui.present
import com.intellij.driver.sdk.ui.shouldBe
import com.intellij.driver.sdk.waitFor
import com.intellij.driver.sdk.waitNotNull
import com.intellij.ide.starter.ide.IDETestContext
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import ru.eda.plgn.bizgen.core.generator_info.GeneratorInfoProvider
import ru.eda.plgn.bizgen.plugin.base.finder_ext.actionButtonByAccessibleNameAndPerform
import ru.eda.plgn.bizgen.plugin.base.finder_ext.chooseGenerator
import ru.eda.plgn.bizgen.plugin.base.finder_ext.clickOnEdt
import ru.eda.plgn.bizgen.plugin.base.finder_ext.radioButtonByVisibleText
import ru.eda.plgn.bizgen.plugin.base.finder_ext.selectRow
import ru.eda.plgn.bizgen.plugin.base.finder_ext.toggleCheckbox
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import javax.swing.JCheckBox
import javax.swing.JList
import javax.swing.JTextField
import kotlin.time.Duration.Companion.seconds

/** Проверка файла настроек между запусками IDE без доступа к сервисам плагина из теста. */
internal class SettingsRestartUITest : RuBizGenSettingsUITest() {
  private val generators = GeneratorInfoProvider.generatorInfos
  private val defaults = generators.map { it.name }
  private val reordered = listOf(generators[1], generators[0]) + generators.drop(2)

  @Test
  internal fun `Первая вставка после штатного перезапуска учитывает все настройки`(@TempDir projectDir: Path) {
    Files.createFile(projectDir.resolve("first.txt"))
    val previous = System.getProperty("bizgen.test.previousPlugin")?.let { Path.of(it) }
    val context = if (previous == null) {
      newContextWithPlugin("settingsRestart", projectDir)
    } else {
      newContextWithPlugin("settingsPrevious", projectDir, previous)
    }
    check(Files.notExists(context.settingsFile))

    context.launch {
      settings {
        checkDefaults()
        rename(0, REQUEST)
        moveAndDisable()
        select(BELL)
        select(SINGLE)
        clipboard().clickOnEdt()
        clipboard().waitSelected(false)
      }
    }
    check(Files.isRegularFile(context.settingsFile)) { "После выхода нет файла " + context.settingsFile }
    if (previous != null) {
      Files.copy(context.settingsFile, context.paths.testHome.resolve("settings-a1.xml"))
    }
    context.launch { checkFirstInsertion() }
  }

  @Test
  internal fun `Группа Ru BizGen и заголовки BELL до переименования и после сброса`(@TempDir projectDir: Path) {
    listOf("original", "renamed", "reset", "hidden").forEach { Files.createFile(projectDir.resolve("$it.txt")) }
    val context = newContextWithPlugin("settingsBell", projectDir)
    context.launch {
      settings {
        checkDefaults()
        select(BELL)
        select(SINGLE)
      }
      checkBell("original.txt", defaults, defaults.first(), "'")
      settings {
        rename(0, REQUEST)
        moveAndDisable()
      }
      checkBell("renamed.txt", activeNames(REQUEST), REQUEST, "'")
      settings {
        actionButtonByAccessibleNameAndPerform("Reset")
        driver.ideFrame { dialog(title = "Сброс Настроек") { button("Yes").clickOnEdt() } }
        waitFor("Восстановлены имена и порядок", 15.seconds) { list { byType(JList::class.java) }.items == defaults }
        checkList(defaults, moved = false)
        checkMode(BELL, SINGLE, copy = true)
      }
      checkBell("reset.txt", defaults, defaults.first(), "'")
      disableGroupLog()
      val value = insertUuid("hidden.txt", defaults, defaults.first(), "'")
      waitFor("При отключённом показе копирование работает", 15.seconds) { driver.getClipboardText().toString() == value }
      check(!hasSubtext("$value добавлен в буфер")) { "После отключения показа появилась подсказка" }
    }
  }

  private fun IdeaFrameUI.disableGroupLog() {
    openSettingsDialog()
    settingsDialog {
      openSettingsPage("Appearance & Behavior", "Notifications")
      content {
        val groups = list { and(byType(JList::class.java), byAccessibleName("Notifications")) }
        groups.shouldBe("Доступны группы уведомлений IDE", present)
        assertEquals(1, groups.items.count { it == "Ru BizGen" })
        groups.selectRow(groups.items.indexOf("Ru BizGen"))
        val log = checkBox { byVisibleText("Show in tool window") }
        log.waitSelected(true)
        log.clickOnEdt()
        log.waitSelected(false)
      }
      okButton.clickOnEdt()
    }
    waitForNoOpenedDialogs()
  }

  private fun IdeaFrameUI.checkBell(file: String, menu: List<String>, name: String, quote: String) {
    val value = insertUuid(file, menu, name, quote)
    waitFor("В буфере UUID из редактора", 15.seconds) { driver.getClipboardText().toString() == value }
    driver.invokeAction("ActivateNotificationsToolWindow")
    notificationsToolWindow {
      waitFor("В журнале есть имя «$name» и UUID одного вызова", 15.seconds) {
        xx { byClass("NotificationComponent") }.list().any { entry ->
          val text = entry.getAllTexts().joinToString(" ") { it.text }
          text.contains(value) && text.contains("Generator: $name")
        }
      }
    }
    driver.invokeAction("ActivateNotificationsToolWindow")
  }

  private fun activeNames(name: String) = namesAfterMove(name).filterIndexed { i, _ -> i != 2 }

  @Test
  internal fun `Профиль предыдущей версии допускает повторное сохранение`(@TempDir projectDir: Path) {
    Files.createFile(projectDir.resolve("first.txt"))
    Files.createFile(projectDir.resolve("order.txt"))
    val context = newContextWithPlugin("settingsUpgrade", projectDir)
    val saved = checkNotNull(javaClass.getResourceAsStream("/settings/previous-plugin.xml")).use { it.readBytes() }
    Files.createDirectories(context.settingsFile.parent)
    Files.write(context.settingsFile, saved, StandardOpenOption.CREATE_NEW)
    assertArrayEquals(saved, Files.readAllBytes(context.settingsFile))

    context.launch {
      checkFirstInsertion()
      settings {
        rename(1, ORDER)
        clipboard().clickOnEdt()
        clipboard().waitSelected(true)
        select("Без обрамления")
      }
    }
    val updated = Files.readString(context.settingsFile)
    check(ORDER in updated && REQUEST !in updated) { "В XML не сохранилось новое имя" }
    context.launch {
      checkBell("order.txt", activeNames(ORDER), ORDER, "")
      settings {
        checkList(namesAfterMove(ORDER), moved = true)
        checkMode(BELL, "Без обрамления", copy = true)
      }
    }
  }

  private val IDETestContext.settingsFile: Path
    get() = paths.configDir.resolve("options/bizgen_plugin_settings.xml")

  private fun IDETestContext.launch(block: IdeaFrameUI.() -> Unit) {
    val result = runIdea(this) { ideFrame { block() } }
    result.failureError?.let { throw it }
  }

  private fun IdeaFrameUI.settings(block: UiComponent.() -> Unit) {
    openSettingsDialog()
    settingsDialog {
      openRuBizGenSettings()
      content(block)
      okButton.clickOnEdt()
    }
    waitForNoOpenedDialogs()
  }

  private fun UiComponent.checkDefaults() {
    checkList(defaults, moved = false)
    checkMode("Выключено", DOUBLE, copy = true)
  }

  private fun UiComponent.checkList(names: List<String>, moved: Boolean) {
    val actions = list { byType(JList::class.java) }
    actions.shouldBe("Список генераторов доступен", present)
    assertEquals(names, actions.items)
    val boxes = driver.cast(actions.component, CheckBoxListRef::class)
    val expected = if (moved) reordered else generators
    expected.forEachIndexed { i, info ->
      assertEquals(info.id, boxes.getItemAt(i), "Идентификатор в строке $i")
      assertEquals(!moved || i != 2, boxes.isItemSelected(info.id), "Активность " + info.name)
    }
  }

  private fun UiComponent.checkMode(mode: String, quote: String, copy: Boolean) {
    radioButtonByVisibleText(mode).shouldBe("Выбран режим $mode") { isSelected }
    radioButtonByVisibleText(quote).shouldBe("Выбрано обрамление $quote") { isSelected }
    clipboard().waitSelected(copy)
  }

  private fun UiComponent.clipboard() = checkBox { byType(JCheckBox::class.java) }

  private fun UiComponent.select(label: String) {
    radioButtonByVisibleText(label).apply {
      clickOnEdt()
      shouldBe("Выбрано «$label»") { isSelected }
    }
  }

  private fun UiComponent.rename(index: Int, name: String) {
    val actions = list { byType(JList::class.java) }
    actions.selectRow(index)
    actionButtonByAccessibleNameAndPerform("Rename")
    driver.ideFrame {
      dialog(title = "Переименование генератора") {
        textField { byType(JTextField::class.java) }.text = name
        okButton.clickOnEdt()
      }
    }
    waitFor("В списке появилось имя $name", 15.seconds) { actions.items[index] == name }
  }

  private fun UiComponent.moveAndDisable() {
    val actions = list { byType(JList::class.java) }
    actions.selectRow(0)
    actionButtonByAccessibleNameAndPerform("Down")
    waitFor("UUID перемещён на вторую позицию", 15.seconds) { actions.items[1] == REQUEST }
    val boxes = driver.cast(actions.component, CheckBoxListRef::class)
    actions.toggleCheckbox(2)
    waitFor("Третий генератор отключён", 15.seconds) { !boxes.isItemSelected(generators[2].id) }
  }

  private fun namesAfterMove(name: String) = reordered.mapIndexed { i, info -> if (i == 1) name else info.name }

  private fun IdeaFrameUI.checkFirstInsertion() {
    val names = namesAfterMove(REQUEST)
    val marker = "bizgen-before-first-insert"
    driver.copyToClipboard(marker)
    insertUuid("first.txt", activeNames(REQUEST), REQUEST, "'")
    check(driver.getClipboardText().toString() == marker) { "Копирование отключено, но буфер изменился" }
    settings {
      checkList(names, moved = true)
      checkMode(BELL, SINGLE, copy = false)
    }
  }

  private fun IdeaFrameUI.insertUuid(file: String, menu: List<String>, name: String, quote: String): String {
    val project = driver.singleProject()
    val path = project.getBasePath() + "/" + file
    val fs = driver.utility(ProfileFileSystem::class).getInstance()
    val target = waitNotNull("Виртуальная файловая система видит $file", 15.seconds) { fs.findFileByPath(path) }
    driver.openEditor(target, project)
    val manager = driver.service<FileEditorManager>(project)
    val editor = waitNotNull("Открыт редактор $file", 15.seconds) {
      manager.getSelectedTextEditor()?.takeIf { it.getVirtualFile().getPath() == path }
    }
    driver.invokeAction("ru.eda.plgn.bizgen.BizGenMainAction")
    val popup = popup()
    popup.shouldBe("Открыто меню Ru BizGen", present)
    // items читает сокращённые подписи ячеек. В иерархии Driver видны полные имена в порядке меню.
    val choices = popup.list { and(byType(JList::class.java), byVisibleText(menu.joinToString(" || "))) }
    choices.shouldBe("Меню содержит только активные действия в сохранённом порядке", present)
    choices.chooseGenerator(menu.indexOf(name))
    val pattern = Regex("$quote([0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12})$quote")
    return waitNotNull("UUID вставлен с выбранным обрамлением", 15.seconds) {
      pattern.matchEntire(editor.getDocument().getText())?.groupValues?.get(1)
    }
  }

  private companion object {
    const val BELL = "Лог событий \"Колокольчик\""
    const val SINGLE = "Одинарные кавычки (')"
    const val DOUBLE = "Двойные кавычки (\")"
    const val REQUEST = "Код заявки"
    const val ORDER = "Код заказа"
  }
}

/** Поиск файла по пути проекта при перезапуске, пока корни модуля ещё недоступны. */
@Remote("com.intellij.openapi.vfs.LocalFileSystem")
internal interface ProfileFileSystem {
  /** Файловая система тестовой IDE. */
  fun getInstance(): ProfileFileSystem

  /** Файл, видимый в дереве проекта. */
  fun findFileByPath(path: String): VirtualFile?
}
