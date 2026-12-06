package dev.taxilane.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.taxilane.domain.io.MachineCapacity
import dev.taxilane.domain.io.ResourceLimitsRepository
import dev.taxilane.domain.model.CapacityProfile
import dev.taxilane.domain.model.DerivedDataQuotaMode
import dev.taxilane.domain.model.ResourceKind
import dev.taxilane.domain.model.ResourceLimits
import dev.taxilane.domain.model.ResourceSettings
import dev.taxilane.domain.usecase.ResolveResourceLimitsUseCase

data class CustomLimitDraft(val text: String, val unlimited: Boolean, val invalid: Boolean = false)

const val DEFAULT_QUOTA_GIGABYTES = 50

class ResourcePreferences(
    private val repository: ResourceLimitsRepository,
    private val resolveLimits: ResolveResourceLimitsUseCase,
    val showsSimulators: Boolean,
    val showsDerivedDataQuota: Boolean = false,
) {
    var settings by mutableStateOf(repository.load())
        private set

    var drafts by mutableStateOf(draftsOf(settings.custom))
        private set

    var buildSlotsDraft by mutableStateOf(limitDraftOf(settings.custom.buildSlots))
        private set

    var quotaDraft by mutableStateOf(quotaDraftOf(settings))
        private set

    val quotaMode: DerivedDataQuotaMode get() = settings.quotaMode

    var leaseDraft by mutableStateOf(CustomLimitDraft(settings.leaseMinutes.toString(), unlimited = false))
        private set

    var desktopTurnDraft by mutableStateOf(CustomLimitDraft(settings.desktopTurnMinutes.toString(), unlimited = false))
        private set

    val kinds: List<ResourceKind>
        get() = listOfNotNull(
            ResourceKind.EMULATOR,
            ResourceKind.IOS_SIMULATOR.takeIf { showsSimulators },
            ResourceKind.GRADLE_DAEMON,
        )

    val effectiveLimits: ResourceLimits get() = resolveLimits.limitsFor(settings)

    fun limitsOf(profile: CapacityProfile): ResourceLimits = resolveLimits.limitsFor(profile, settings.custom)

    fun choose(profile: CapacityProfile) {
        if (profile == settings.profile) return
        save(settings.copy(profile = profile))
    }

    fun draft(kind: ResourceKind): CustomLimitDraft = drafts.getValue(kind)

    fun edit(kind: ResourceKind, text: String) {
        drafts = drafts + (kind to positiveDraft(text) { saveCustom(kind, it) })
    }

    fun setUnlimited(kind: ResourceKind, unlimited: Boolean) {
        drafts = drafts + (kind to toggledDraft(unlimited, settings.custom.forKind(kind)) { saveCustom(kind, it) })
    }

    fun editBuildSlots(text: String) {
        buildSlotsDraft = positiveDraft(text) { saveBuildSlots(it) }
    }

    fun setBuildSlotsUnlimited(unlimited: Boolean) {
        buildSlotsDraft = toggledDraft(unlimited, settings.custom.buildSlots, ::saveBuildSlots)
    }

    private fun toggledDraft(unlimited: Boolean, stored: Int?, store: (Int?) -> Unit): CustomLimitDraft {
        val limit = if (unlimited) null else stored ?: DEFAULT_CUSTOM_LIMIT
        store(limit)
        return limitDraftOf(limit)
    }

    fun editQuota(text: String) {
        val number = text.trim().toIntOrNull()?.takeIf { it > 0 }
        if (number == null) {
            quotaDraft = CustomLimitDraft(text, unlimited = false, invalid = true)
            return
        }
        quotaDraft = CustomLimitDraft(number.toString(), unlimited = false)
        save(settings.copy(derivedDataQuotaGigabytes = number, derivedDataQuotaMode = DerivedDataQuotaMode.FIXED))
    }

    fun editLease(text: String) {
        leaseDraft = positiveDraft(text) { save(settings.copy(leaseMinutes = it)) }
    }

    fun editDesktopTurn(text: String) {
        desktopTurnDraft = positiveDraft(text) { save(settings.copy(desktopTurnMinutes = it)) }
    }

    private fun positiveDraft(text: String, store: (Int) -> Unit): CustomLimitDraft {
        val number = text.trim().toIntOrNull()?.takeIf { it > 0 } ?: return CustomLimitDraft(text, unlimited = false, invalid = true)
        store(number)
        return CustomLimitDraft(number.toString(), unlimited = false)
    }

    fun chooseQuotaMode(mode: DerivedDataQuotaMode) {
        if (mode == quotaMode) return
        val gigabytes = settings.derivedDataQuotaGigabytes ?: DEFAULT_QUOTA_GIGABYTES
        val updated = if (mode == DerivedDataQuotaMode.FIXED) {
            settings.copy(derivedDataQuotaGigabytes = gigabytes, derivedDataQuotaMode = mode)
        } else {
            settings.copy(derivedDataQuotaMode = mode)
        }
        save(updated)
        quotaDraft = quotaDraftOf(updated)
    }

    private fun saveCustom(kind: ResourceKind, limit: Int?) {
        val current = settings.custom
        val updated = when (kind) {
            ResourceKind.EMULATOR -> current.copy(emulators = limit)
            ResourceKind.IOS_SIMULATOR -> current.copy(simulators = limit)
            ResourceKind.GRADLE_DAEMON -> current.copy(gradleDaemons = limit)
        }
        save(settings.copy(custom = updated))
    }

    private fun saveBuildSlots(limit: Int?) {
        save(settings.copy(custom = settings.custom.copy(buildSlots = limit)))
    }

    private fun save(updated: ResourceSettings) {
        settings = updated
        repository.save(updated)
    }

    companion object {
        const val DEFAULT_CUSTOM_LIMIT = 2

        private fun quotaDraftOf(settings: ResourceSettings) = CustomLimitDraft(
            (settings.derivedDataQuotaGigabytes ?: DEFAULT_QUOTA_GIGABYTES).toString(),
            unlimited = settings.quotaMode != DerivedDataQuotaMode.FIXED,
        )

        private fun draftsOf(custom: ResourceLimits): Map<ResourceKind, CustomLimitDraft> =
            ResourceKind.entries.associateWith { kind -> limitDraftOf(custom.forKind(kind)) }

        private fun limitDraftOf(limit: Int?) = CustomLimitDraft(limit?.toString().orEmpty(), unlimited = limit == null)

        val NONE = ResourcePreferences(
            repository = NoResourceLimits,
            resolveLimits = ResolveResourceLimitsUseCase(repository = NoResourceLimits, capacity = NoMachineCapacity),
            showsSimulators = false,
        )
    }
}

internal object NoResourceLimits : ResourceLimitsRepository {
    override fun load() = ResourceSettings()
    override fun save(settings: ResourceSettings) = Unit
}

internal object NoMachineCapacity : MachineCapacity {
    override fun totalMemoryBytes(): Long? = null
    override fun cores(): Int = 1
}
