package ru.eda.plgn.bizgen.plugin.notification

import com.intellij.notification.Notification
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.Notifications
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.ui.popup.Balloon
import com.intellij.openapi.ui.popup.BalloonBuilder
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.testFramework.junit5.TestDisposable
import com.intellij.util.messages.MessageBus
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import ru.eda.plgn.bizgen.core.generator.GeneratorResult
import ru.eda.plgn.bizgen.plugin.BaseIdeaTest
import ru.eda.plgn.bizgen.plugin.settings.model.BizGenAppSettings.BizGenNotificationMode

/** Записывает события до освобождения тестовой подписки. */
internal fun MessageBus.recordNotifications(disposable: Disposable): List<Notification> {
  val events = mutableListOf<Notification>()
  connect(disposable).subscribe(Notifications.TOPIC, object : Notifications {
    override fun notify(notification: Notification) {
      events.add(notification)
    }
  })
  return events
}

/** Проверки выбора канала и содержимого уведомлений о копировании. */
internal class NotificationServiceTest : BaseIdeaTest(openProject = true) {
  private val underTest = NotificationServiceImpl()
  private val applicationBus get() = ApplicationManager.getApplication().messageBus

  private fun context(name: String, value: String): NotificationCtx<String> {
    val editor = mockk<Editor>()
    every { editor.project } returns projectFixture.get()
    return NotificationCtx(NotificationCtx.ActionInfo("id", name), editor, GeneratorResult(toEditor = "Текст редактора", toClipboard = value))
  }

  @Test
  fun `Только проект получает по одному BELL с текущим именем и полным значением`(@TestDisposable disposable: Disposable) {
    val settings = replaceServiceInApp<NotificationSettingsView>(disposable)
    every { settings.getNotificationMode() } returns BizGenNotificationMode.BELL
    val global = applicationBus.recordNotifications(disposable)
    val events = projectFixture.get().messageBus.recordNotifications(disposable)
    val names = listOf("UUID как строка", "Код заявки", "UUID как строка")
    names.forEachIndexed { index, name ->
      val value = "$index-" + "а".repeat(300)
      underTest.sendNotification(context(name, value))
      assertEquals(index + 1, events.size)
      with(events.last()) {
        assertEquals("Ru BizGen", groupId)
        assertEquals("Generator: $name", title)
        assertEquals("$value добавлен в буфер", content)
      }
    }
    assertEquals(0, global.size)
    assertTrue(NotificationGroupManager.getInstance().isGroupRegistered("Ru BizGen"))
  }

  @Test
  fun `Для DISABLE нет уведомлений, для HINT ровно одна подсказка на вызов`(@TestDisposable disposable: Disposable) {
    val settings = replaceServiceInApp<NotificationSettingsView>(disposable)
    val global = applicationBus.recordNotifications(disposable)
    val events = projectFixture.get().messageBus.recordNotifications(disposable)
    val factory = mockk<JBPopupFactory>()
    val builder = mockk<BalloonBuilder>()
    val balloon = mockk<Balloon>(relaxed = true)
    every { factory.createHtmlTextBalloonBuilder(any(), any(), any(), any()) } returns builder
    every { factory.guessBestPopupLocation(any<Editor>()) } returns mockk(relaxed = true)
    every { builder.setFadeoutTime(any()) } returns builder
    every { builder.createBalloon() } returns balloon
    mockkStatic(JBPopupFactory::class) {
      every { JBPopupFactory.getInstance() } returns factory
      every { settings.getNotificationMode() } returns BizGenNotificationMode.DISABLE
      underTest.sendNotification(context("Действие", "Текст"))
      verify(exactly = 0) { builder.createBalloon() }

      every { settings.getNotificationMode() } returns BizGenNotificationMode.HINT
      underTest.sendNotification(context("Действие", "Текст"))
      verify(exactly = 1) { factory.createHtmlTextBalloonBuilder("Текст добавлен в буфер", any(), any(), any()) }
      verify(exactly = 1) { builder.createBalloon() }
      val longText = "а".repeat(300)
      underTest.sendNotification(context("Действие", longText))
      val expected = longText.take(100) + "... добавлен в буфер"
      verify(exactly = 1) { factory.createHtmlTextBalloonBuilder(expected, any(), any(), any()) }
      verify(exactly = 2) { builder.createBalloon() }
    }
    assertEquals(0, events.size)
    assertEquals(0, global.size)
  }
}
