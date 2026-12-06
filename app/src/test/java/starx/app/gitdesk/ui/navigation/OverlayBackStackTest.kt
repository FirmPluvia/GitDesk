package starx.app.gitdesk.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayBackStackTest {

    private enum class TestRoute { CODE, SECRETS, WEBHOOKS }

    @Test
    fun `push pop deduplicate and clear work in LIFO order`() {
        val stack = OverlayBackStack<TestRoute>()
        assertTrue(stack.isEmpty)
        assertNull(stack.current)

        stack.push(TestRoute.CODE)
        stack.push(TestRoute.SECRETS)
        stack.push(TestRoute.SECRETS) // consecutive duplicate ignored
        assertEquals(listOf(TestRoute.CODE, TestRoute.SECRETS), stack.entries)
        assertEquals(TestRoute.SECRETS, stack.current)

        stack.push(TestRoute.CODE) // moves existing to top
        assertEquals(listOf(TestRoute.SECRETS, TestRoute.CODE), stack.entries)

        assertEquals(TestRoute.CODE, stack.pop())
        assertEquals(TestRoute.SECRETS, stack.current)

        stack.clear()
        assertTrue(stack.isEmpty)
    }
}
