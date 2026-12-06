package dev.taxilane.cli

import dev.taxilane.domain.model.ComposeLeftoversReport
import dev.taxilane.domain.usecase.ComposeTeardown

internal fun reportComposeTeardown(teardown: ComposeTeardown, kept: String, say: (String) -> Unit, warn: (String) -> Unit) {
    teardown.down?.let { down ->
        down.takenDown.forEach { say("took down Compose project $it") }
        down.failures.forEach { warn("taxilane: couldn't take down Compose project ${it.name}: ${it.detail}") }
    }
    teardown.unavailable?.let { warn("taxilane: Docker isn't available ($it), so $kept") }
    teardown.resources?.let { reportComposeLeftovers(it, say, warn) }
}

internal fun reportComposeLeftovers(report: ComposeLeftoversReport, say: (String) -> Unit, warn: (String) -> Unit) {
    report.removed.forEach { say("removed ${it.kind.id} ${it.name}") }
    report.kept.forEach { say("kept ${it.kind.id} ${it.name}") }
    report.failures.forEach { warn("taxilane: couldn't remove ${it.resource.kind.id} ${it.resource.name}: ${it.detail}") }
}

internal const val REMOVED_WORKTREE_PROJECTS_HINT = "Run 'taxilane compose down' to take down the projects of removed worktrees."
