package starx.app.gitdesk.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReposTopBarCustomizationTest {

    @Test
    fun defaultsToFiveIconsWithCommandPaletteInsteadOfOrganizations() {
        val cfg = UiCustomizationConfig()
        val visible = cfg.visibleReposTopBarActions()

        assertEquals(5, visible.size)
        assertEquals(
            listOf(
                ReposTopBarActionId.COMMAND_PALETTE,
                ReposTopBarActionId.DASHBOARD,
                ReposTopBarActionId.NOTIFICATIONS,
                ReposTopBarActionId.CREATE_REPO,
                ReposTopBarActionId.REFRESH
            ),
            visible
        )
        assertTrue(ReposTopBarActionId.COMMAND_PALETTE in visible)
        assertFalse(ReposTopBarActionId.ORGANIZATIONS in visible)
    }

    @Test
    fun capsVisibleIconsAtFiveAndPreservesCustomOrder() {
        val customOrder = listOf(
            ReposTopBarActionId.REFRESH,
            ReposTopBarActionId.ORGANIZATIONS,
            ReposTopBarActionId.COMMAND_PALETTE,
            ReposTopBarActionId.NOTIFICATIONS,
            ReposTopBarActionId.DASHBOARD,
            ReposTopBarActionId.CREATE_REPO
        )
        val cfg = UiCustomizationConfig(
            reposTopBarActionOrder = customOrder,
            hiddenReposTopBarActions = emptySet()
        )
        val visible = cfg.visibleReposTopBarActions()

        assertEquals(ReposTopBarActionId.MAX_VISIBLE_COUNT, visible.size)
        assertEquals(customOrder.take(5), visible)
    }

    @Test
    fun allowsFewerThanFiveIcons() {
        val cfg = UiCustomizationConfig(
            hiddenReposTopBarActions = setOf(
                ReposTopBarActionId.ORGANIZATIONS,
                ReposTopBarActionId.CREATE_REPO,
                ReposTopBarActionId.DASHBOARD
            )
        )
        val visible = cfg.visibleReposTopBarActions()
        assertEquals(3, visible.size)
        assertEquals(
            listOf(
                ReposTopBarActionId.COMMAND_PALETTE,
                ReposTopBarActionId.NOTIFICATIONS,
                ReposTopBarActionId.REFRESH
            ),
            visible
        )
    }
}
