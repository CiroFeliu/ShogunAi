package dev.taxilane.ui.machine

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import dev.taxilane.ui.components.ColumnSpec
import dev.taxilane.ui.components.GroupTitle
import dev.taxilane.ui.i18n.LocalStrings

@Composable
fun BuildSlotsView(machine: MachineResources, onOpenWorktree: (String, String) -> Unit) {
    val strings = LocalStrings.current
    val watch = machine.buildTurn
    MachineViewFrame(strings.buildSlotsTitle) {
        MachineSecondaryText(strings.buildSlotsExplanation)
        MachineErrorNotice(watch.failure, watch::dismissFailure)
        val state = watch.state ?: return@MachineViewFrame
        MachineSecondaryText(strings.buildSlotsLimit(state.limit))
        if (state.running.isEmpty()) {
            MachineSecondaryText(strings.buildSlotsIdle)
        }
        state.running.forEach { build ->
            HorizontalDivider()
            MachineRow(
                machineCell(MachineOwnerColumn) { OwnerCell(machine.ownerOfPath(build.worktreePath), machine::projectName, onOpenWorktree) },
                machineCell(MachineMainColumn) { MachineDataText(build.command) },
                machineCell(MachineOwnerColumn) { MachineStateText(strings.buildRunningSince(clockTime(build.since))) },
            )
        }
        if (state.waiting.isNotEmpty()) {
            GroupTitle(strings.buildSlotsWaitingTitle)
            state.waiting.forEachIndexed { index, ticket ->
                HorizontalDivider()
                MachineRow(
                    machineCell(ColumnSpec(width = WaitPositionColumnWidth)) { MachineDataText("${index + 1}.") },
                    machineCell(MachineMainColumn) { OwnerCell(machine.ownerOfPath(ticket.worktreePath), machine::projectName, onOpenWorktree) },
                    machineCell(MachineOwnerColumn) { MachineStateText(strings.buildWaitingSince(clockTime(ticket.since))) },
                )
            }
        }
    }
}

private val WaitPositionColumnWidth = 24.dp
