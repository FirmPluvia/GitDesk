package starx.app.gitdesk.ui.i18n

import org.junit.Assert.assertEquals
import org.junit.Test
import starx.app.gitdesk.domain.model.AppLanguage

class AppStringsTest {

    @Test
    fun `resolve respects language, fullChineseTerms and custom overrides`() {
        val zhDefault = I18nCatalog.resolve(AppLanguage.ZH, fullChineseTerms = false, customOverrides = emptyMap(), systemIsChinese = true)
        assertEquals("Actions", zhDefault.termActions)

        val zhFull = I18nCatalog.resolve(AppLanguage.ZH, fullChineseTerms = true, customOverrides = emptyMap(), systemIsChinese = true)
        assertEquals("工作流", zhFull.termActions)

        val enCustom = I18nCatalog.resolve(AppLanguage.EN, fullChineseTerms = false, customOverrides = mapOf("repos.title" to "My Projects"), systemIsChinese = false)
        assertEquals("My Projects", enCustom["repos.title"])
        assertEquals("Soft Wrap", enCustom["code.soft_wrap"])
    }
}
