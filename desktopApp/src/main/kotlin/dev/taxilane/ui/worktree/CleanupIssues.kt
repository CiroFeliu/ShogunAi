package dev.taxilane.ui.worktree

import dev.taxilane.domain.usecase.CleanupReport
import dev.taxilane.domain.usecase.ComposeTeardown

internal fun CleanupReport.hasIssues(): Boolean =
    failures.isNotEmpty() || keptBranches.isNotEmpty() || composeUnavailable != null ||
        composeDown?.failures.orEmpty().isNotEmpty() || composeResources?.failures.orEmpty().isNotEmpty()

internal fun composeTeardownIssues(compose: ComposeTeardown): CleanupReport? =
    CleanupReport(emptyList(), emptyList(), emptyList(), composeDown = compose.down, composeUnavailable = compose.unavailable, composeResources = compose.resources)
        .takeIf { it.hasIssues() }
