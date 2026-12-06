package dev.taxilane.domain.usecase

import dev.taxilane.domain.FakeClaudeSessionRegistry
import dev.taxilane.domain.model.ClaudeSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClaudeSessionNamingTest {

    private val folder = "/projects/worktrees/task-123"

    @Test
    fun `a name is only added to a claude command`() {
        val naming = ClaudeSessionNaming()

        assertEquals("claude -n task", naming.named("claude", "task"))
        assertEquals("codex", naming.named("codex", "task"))
        assertEquals("claude", naming.named("claude", null))
    }

    @Test
    fun `the focused session is the expected one or else the newest named one`() {
        val registry = FakeClaudeSessionRegistry(
            listOf(
                ClaudeSession(1, folder, null, startedAt = 30),
                ClaudeSession(2, folder, "older", startedAt = null),
                ClaudeSession(3, folder, "newer", startedAt = 20),
                ClaudeSession(5, folder, "middle", startedAt = 10),
                ClaudeSession(4, "/elsewhere", "elsewhere", startedAt = 40),
                ClaudeSession(6, "/two", "first", startedAt = 1),
                ClaudeSession(7, "/two", "second", startedAt = null),
            ),
        )
        val naming = ClaudeSessionNaming(registry, isClaudeProcessAlive = { true })

        assertEquals(listOf("older", "newer", "middle"), naming.preferredSessions(folder, "older").map { it.second })
        assertEquals(listOf("newer", "middle", "older"), naming.preferredSessions(folder, "missing").map { it.second })
        assertEquals(emptyList(), naming.preferredSessions("/empty", null))
        assertEquals(listOf("first", "second"), naming.preferredSessions("/two", null).map { it.second })
        assertEquals(listOf("elsewhere"), naming.preferredSessions("/elsewhere", null).map { it.second })
    }

    @Test
    fun `a session whose process can't be checked is kept`() {
        val registry = FakeClaudeSessionRegistry(listOf(ClaudeSession(1, folder, "task")))
        val naming = ClaudeSessionNaming(registry, isClaudeProcessAlive = { error("no access") })

        assertEquals(listOf(1L), naming.liveSessionsIn(folder).map { it.pid })
    }
}
