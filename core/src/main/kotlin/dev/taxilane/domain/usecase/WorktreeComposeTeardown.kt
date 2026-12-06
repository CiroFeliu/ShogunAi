package dev.taxilane.domain.usecase

import dev.taxilane.domain.io.ComposeProjectRegistry
import dev.taxilane.domain.io.ComposeProjectSource
import dev.taxilane.domain.model.ComposeDownReport
import dev.taxilane.domain.model.ComposeLeftoversReport
import dev.taxilane.domain.model.ProjectConfig
import dev.taxilane.domain.model.WorktreeError
import dev.taxilane.domain.model.normalizePath
import dev.taxilane.domain.model.runSuspendCatching

data class ComposeTeardown(
    val down: ComposeDownReport? = null,
    val unavailable: String? = null,
    val resources: ComposeLeftoversReport? = null,
)

class WorktreeComposeTeardown(
    private val config: ProjectConfig,
    private val composeProjects: ComposeProjectSource?,
    private val composeRegistry: ComposeProjectRegistry?,
) {

    suspend operator fun invoke(removedPaths: List<String>, removeVolumes: Boolean): ComposeTeardown? {
        val source = composeProjects ?: return null
        if (removedPaths.isEmpty()) return null
        return runSuspendCatching {
            val names = projectNamesOf(removedPaths)
            val existing = source.list().map { it.name }.filter { it in names }
            val down = TakeDownComposeProjectsUseCase(source)(existing)
            val resources = source.listResources().filter { it.project in names }
            ComposeTeardown(down = down, resources = RemoveComposeLeftoversUseCase(source, composeRegistry)(resources, removeVolumes, config.baseRepositoryPath))
        }.getOrElse { ComposeTeardown(unavailable = (it as? WorktreeError.DockerUnavailable)?.reason ?: it.message.orEmpty()) }
    }

    private suspend fun projectNamesOf(removedPaths: List<String>): Set<String> {
        val paths = removedPaths.map(::normalizePath).toSet()
        val recorded = composeRegistry?.let { runSuspendCatching { it.entries(config.baseRepositoryPath) }.getOrDefault(emptyList()) }.orEmpty()
            .filter { normalizePath(it.worktreePath) in paths }
            .map { it.project }
        return removedPaths.map { worktreeComposeProjectName(config.baseRepositoryPath, it) }.toSet() + recorded
    }
}
