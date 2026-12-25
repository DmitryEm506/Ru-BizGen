package ru.eda.plgn.bizgen.plugin.settings.persistent

import com.intellij.openapi.Disposable
import com.intellij.openapi.util.JDOMUtil
import com.intellij.testFramework.junit5.TestDisposable
import com.intellij.util.xmlb.XmlSerializer
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import ru.eda.plgn.bizgen.plugin.BaseIdeaTest
import ru.eda.plgn.bizgen.plugin.actions.GeneratorActionProvider
import ru.eda.plgn.bizgen.plugin.actions.GeneratorActionProviderImpl
import ru.eda.plgn.bizgen.plugin.actions.GeneratorAnAction
import ru.eda.plgn.bizgen.plugin.settings.model.BizGenAppSettings
import ru.eda.plgn.bizgen.plugin.settings.model.BizGenAppSettings.PersistenceActionSetting
import java.nio.file.Files
import java.nio.file.Path

/**
 * Интеграционные тесты для [BizGenAppSettingsPersistent].
 *
 * @author Dmitry_Emelyanenko
 */
internal class BizGenAppSettingsPersistentTest : BaseIdeaTest() {
  private val underTest = BizGenAppSettingsPersistent()

  @Test
  @DisplayName("Профиль прежнего плагина восстанавливает общие настройки и действия по идентификаторам")
  fun previousPlugin(@TestDisposable disposable: Disposable) {
    val provider = replaceServiceInApp<GeneratorActionProvider>(GeneratorActionProviderImpl(), disposable)
    val root = checkNotNull(javaClass.getResourceAsStream("/settings/previous-plugin.xml")).use { JDOMUtil.load(it) }
    val component = root.getChildren("component").single()
    assertEquals("Ru BizGen", component.getAttributeValue("name"))
    underTest.loadState(XmlSerializer.deserialize(component, BizGenAppSettings::class.java))

    val state = underTest.settings()
    assertEquals(BizGenAppSettings.BizGenNotificationMode.BELL, state.notificationMode)
    assertEquals(false, state.insToClipboard)
    assertEquals("'", state.escapeChar)
    val infos = provider.getInfos()
    val actions = state.actualActions
    assertEquals(infos.size, actions.size)
    assertEquals(actions.size, actions.distinctBy { it.id }.size)
    val byId = actions.associateBy { it.id }
    assertEquals(infos.map { it.id }.toSet(), byId.keys)
    val order = listOf(infos[1], infos[0]) + infos.drop(2)
    order.forEachIndexed { index, info ->
      val action = byId.getValue(info.id)
      assertEquals(index, action.position, info.id)
      assertEquals(index != 2, action.active, info.id)
      assertEquals(if (index == 1) "Код заявки" else "", action.customName, info.id)
      assertEquals(if (index == 1) "Код заявки" else info.name, action.description, info.id)
    }
    val uuid = provider.getAnActions().single { it.id == infos.first().id }
    assertEquals("Код заявки", uuid.templatePresentation.text)
    assertEquals("UUID как строка", infos.first().name)
  }

  @Test
  fun `Should return current state`() {
    val settings = BizGenAppSettings()
    underTest.settings = settings

    underTest.state shouldBe settings
  }

  @Test
  fun `Should restore from default when updater throw exception`(@TestDisposable disposable: Disposable) {
    // given
    underTest.settings = BizGenAppSettings().also { it.restoreFromDefault() }
    val newSettings = BizGenAppSettings().apply { actualActions = mutableListOf(PersistenceActionSetting(id = "test-id")) }

    // and
    val updater = replaceServiceInApp<BizGenAppSettingsSoftUpdater>(disposable)
    every { updater.softUpdateActions(any()) } throws Exception("Ops when update actions")

    // when
    underTest.loadState(newSettings)

    // then
    underTest.settings shouldBe newSettings
  }

  @Test
  fun `Should load state when action IDs match`(@TestDisposable disposable: Disposable) {
    // given
    val storedActions = mutableListOf<PersistenceActionSetting>()
    underTest.settings = BizGenAppSettings().also { it.actualActions = storedActions }
    val newActions = mutableListOf(PersistenceActionSetting(id = "test-id"))

    // and
    val updater = replaceServiceInApp<BizGenAppSettingsSoftUpdater>(disposable)
    every { updater.softUpdateActions(storedActions) } returns newActions

    // when
    underTest.loadState(underTest.settings)

    // then
    underTest.settings.actualActions shouldBe newActions
  }

  @Test
  @DisplayName("Загрузка прежних банковских ID сохраняет порядок, активность и пользовательские имена")
  fun loadRussianBankDetails(@TestDisposable disposable: Disposable) {
    val provider = replaceServiceInApp<GeneratorActionProvider>(GeneratorActionProviderImpl(), disposable)
    val iban = "IbanRu_13cbe98c-fc00-4a93-8be9-8cfc00ca93d2"
    val account = "BankAccount_9009b9eb-f622-4599-89b9-ebf622559957"
    val saved = BizGenAppSettings().apply {
      actualActions = mutableListOf(
        PersistenceActionSetting(id = iban, position = 0, active = false, customName = "Мой IBAN"),
        PersistenceActionSetting(id = account, position = 1, active = true, customName = "Мой коррсчёт"),
      )
    }

    underTest.loadState(saved.deepCopy())

    val loaded = underTest.settings.actualActions.take(2)
    assertEquals(saved.actualActions.map { it.copy(description = it.customName) }, loaded)
    val actions = provider.getAnActions().associateBy { it.id }
    for (setting in saved.actualActions) {
      assertEquals(setting.customName, actions.getValue(setting.id).templatePresentation.text)
    }
  }

  @Test
  @Suppress("LocalVariableName")
  fun `Should deserialized correctly xml settings version 1_10`() {
    val settingsV1_10 = loadSettingsFromFile("bizgen_plugin_settings_v1_10.xml")

    settingsV1_10 shouldNotBe null
  }

  fun loadSettingsFromFile(fileName: String): BizGenAppSettings {
    return Files.readString(Path.of("src/test/resources/settings/$fileName"))
      .let(JDOMUtil::load)
      .let { element -> XmlSerializer.deserialize(element, BizGenAppSettings::class.java) }
  }

  @Test
  fun `Should apply custom names to actions on loadState`(@TestDisposable disposable: Disposable) {
    val action = TestGeneratorAction
    action.templatePresentation.text = action.name

    val provider = replaceServiceInApp<GeneratorActionProvider>(disposable)
    every { provider.getAnActions() } returns listOf<GeneratorAnAction>(action)
    every { provider.getInfos() } returns listOf(action)

    val updater = replaceServiceInApp<BizGenAppSettingsSoftUpdater>(disposable)
    val settings = BizGenAppSettings().apply {
      actualActions = mutableListOf(
        PersistenceActionSetting(
          id = action.id,
          position = 0,
          description = action.name,
          active = true,
          customName = "My Custom Generator",
        )
      )
    }
    every { updater.softUpdateActions(any()) } returns settings.actualActions

    underTest.loadState(settings)

    action.templatePresentation.text shouldBe "My Custom Generator"
  }

  @Test
  fun `Should not change action name when custom name is blank`(@TestDisposable disposable: Disposable) {
    val action = TestGeneratorAction
    action.templatePresentation.text = action.name

    val provider = replaceServiceInApp<GeneratorActionProvider>(disposable)
    every { provider.getAnActions() } returns listOf<GeneratorAnAction>(action)
    every { provider.getInfos() } returns listOf(action)

    val updater = replaceServiceInApp<BizGenAppSettingsSoftUpdater>(disposable)
    val settings = BizGenAppSettings().apply {
      actualActions = mutableListOf(
        PersistenceActionSetting(
          id = action.id,
          position = 0,
          description = action.name,
          active = true,
          customName = "",
        )
      )
    }
    every { updater.softUpdateActions(any()) } returns settings.actualActions

    underTest.loadState(settings)

    action.templatePresentation.text shouldBe action.name
  }

  @Test
  fun `Should reset action name to default when custom name was set but is now blank`(@TestDisposable disposable: Disposable) {
    val action = TestGeneratorAction
    action.templatePresentation.text = "Old Custom Name"

    val provider = replaceServiceInApp<GeneratorActionProvider>(disposable)
    every { provider.getAnActions() } returns listOf<GeneratorAnAction>(action)
    every { provider.getInfos() } returns listOf(action)

    val updater = replaceServiceInApp<BizGenAppSettingsSoftUpdater>(disposable)
    val settings = BizGenAppSettings().apply {
      actualActions = mutableListOf(
        PersistenceActionSetting(
          id = action.id,
          position = 0,
          description = action.name,
          active = true,
          customName = "",
        )
      )
    }
    every { updater.softUpdateActions(any()) } returns settings.actualActions

    underTest.loadState(settings)

    action.templatePresentation.text shouldBe action.name
  }

  @Test
  fun `Should not fail when custom name references unknown action`(@TestDisposable disposable: Disposable) {
    val action = TestGeneratorAction
    action.templatePresentation.text = action.name

    val provider = replaceServiceInApp<GeneratorActionProvider>(disposable)
    every { provider.getAnActions() } returns listOf<GeneratorAnAction>(action)
    every { provider.getInfos() } returns listOf(action)

    val updater = replaceServiceInApp<BizGenAppSettingsSoftUpdater>(disposable)
    val settings = BizGenAppSettings().apply {
      actualActions = mutableListOf(
        PersistenceActionSetting(
          id = "non-existent-id",
          position = 0,
          description = "Unknown",
          active = true,
          customName = "Ghost Name",
        )
      )
    }
    every { updater.softUpdateActions(any()) } returns settings.actualActions

    underTest.loadState(settings)

    action.templatePresentation.text shouldBe action.name
  }
}
