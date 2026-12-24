package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.PackingChecklist
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.PackingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Жинау тізімінің ережелерін тексереді. */
class PackingChecklistTest {

    private val passport = PackingEntry.Own(id = 1, name = "Паспорт", isPacked = false)

    @Test
    fun `suggestions come first and own items follow`() {
        val list = PackingChecklist.create(
            suggested = listOf(PackingItem.WARM_JACKET, PackingItem.UMBRELLA),
            packedSuggestions = setOf(PackingItem.UMBRELLA),
            own = listOf(passport),
        )

        assertEquals(
            listOf(
                PackingEntry.Suggested(PackingItem.WARM_JACKET, isPacked = false),
                PackingEntry.Suggested(PackingItem.UMBRELLA, isPacked = true),
                passport,
            ),
            list.entries,
        )
        assertEquals(1, list.packedCount)
        assertFalse(list.isComplete)
    }

    @Test
    fun `packed item stays when the forecast changes`() {
        val list = PackingChecklist.create(
            suggested = listOf(PackingItem.SUNGLASSES),
            packedSuggestions = setOf(PackingItem.UMBRELLA),
            own = emptyList(),
        )

        assertTrue(PackingEntry.Suggested(PackingItem.UMBRELLA, isPacked = true) in list.entries)
        assertEquals(2, list.entries.size)
    }

    @Test
    fun `list is complete only when everything is packed`() {
        assertFalse(PackingChecklist().isComplete)
        assertFalse(PackingChecklist(listOf(passport)).isComplete)
        assertTrue(PackingChecklist(listOf(passport.copy(isPacked = true))).isComplete)
    }

    @Test
    fun `own item is recognised in any case and with spaces`() {
        val list = PackingChecklist(listOf(passport))

        assertTrue(list.hasOwn("  паспорт "))
        assertFalse(list.hasOwn("Билет"))
    }
}
