package dev.taxilane.domain.usecase

import dev.taxilane.domain.FakeResourceLimitsRepository
import dev.taxilane.domain.io.MachineCapacity
import dev.taxilane.domain.model.BYTES_PER_GIGABYTE
import dev.taxilane.domain.model.CapacityProfile
import dev.taxilane.domain.model.ResourceLimits
import dev.taxilane.domain.model.ResourceSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BuildSlotsTest {

    private fun machine(gigabytes: Long?, cores: Int) = object : MachineCapacity {
        override fun totalMemoryBytes(): Long? = gigabytes?.let { it * BYTES_PER_GIGABYTE }
        override fun cores(): Int = cores
    }

    private fun slots(settings: ResourceSettings, gigabytes: Long? = 64, cores: Int = 16): Int? =
        ResolveResourceLimitsUseCase(FakeResourceLimitsRepository(settings), machine(gigabytes, cores)).buildSlots()

    private fun automaticSlots(gigabytes: Long?, cores: Int): Int? = slots(ResourceSettings(profile = CapacityProfile.AUTOMATIC), gigabytes, cores)

    @Test
    fun `fixed profiles give fixed slots`() {
        assertEquals(1, slots(ResourceSettings(profile = CapacityProfile.LIGHT)))
        assertEquals(2, slots(ResourceSettings(profile = CapacityProfile.BALANCED)))
        assertNull(slots(ResourceSettings(profile = CapacityProfile.PER_WORKTREE)))
    }

    @Test
    fun `automatic slots follow memory and cores`() {
        assertEquals(1, automaticSlots(16, 8))
        assertEquals(2, automaticSlots(32, 12))
        assertEquals(4, automaticSlots(64, 16))
        assertEquals(2, automaticSlots(128, 8))
        assertEquals(4, automaticSlots(256, 64))
        assertEquals(1, automaticSlots(8, 2))
        assertEquals(1, automaticSlots(null, 16))
    }

    @Test
    fun `custom uses its own builds at once`() {
        val custom = ResourceSettings(profile = CapacityProfile.CUSTOM, custom = ResourceLimits(emulators = 2, simulators = 2, gradleDaemons = 6, buildSlots = 2))

        assertEquals(2, slots(custom, gigabytes = 24, cores = 12))
        assertEquals(2, slots(custom, gigabytes = 64, cores = 16))
    }

    @Test
    fun `custom without a build limit lets every build run`() {
        assertNull(slots(ResourceSettings(profile = CapacityProfile.CUSTOM, custom = ResourceLimits(buildSlots = null))))
    }

    @Test
    fun `a new custom profile starts with one build at once`() {
        assertEquals(1, slots(ResourceSettings(profile = CapacityProfile.CUSTOM)))
    }

    @Test
    fun `unreadable settings use the automatic slots`() {
        val repository = FakeResourceLimitsRepository().apply { loadFailure = IllegalStateException("unreadable") }

        assertEquals(4, ResolveResourceLimitsUseCase(repository, machine(64, 16)).buildSlots())
    }
}
