package com.example.weathertripplanner.domain.logic

/** Жинау тізімінің бір жолы. */
sealed interface PackingEntry {
    val isPacked: Boolean

    /** Болжамға қарап қолданба ұсынған зат. */
    data class Suggested(val item: PackingItem, override val isPacked: Boolean) : PackingEntry

    /** Пайдаланушы өзі қосқан зат: «Паспорт», «Зарядтағыш»... */
    data class Own(val id: Long, val name: String, override val isPacked: Boolean) : PackingEntry
}

/** Бір сапардың жинау тізімі: алдымен қолданбаның ұсыныстары, содан кейін өз заттары. */
data class PackingChecklist(val entries: List<PackingEntry> = emptyList()) {

    val packedCount: Int get() = entries.count { it.isPacked }

    /** Бос тізім «дайын» деп саналмайды. */
    val isComplete: Boolean get() = entries.isNotEmpty() && packedCount == entries.size

    /** Осындай өз заты бар ма? Бас әріп пен кіші әріптің айырмасы жоқ. */
    fun hasOwn(name: String): Boolean =
        entries.any { it is PackingEntry.Own && it.name.equals(name.trim(), ignoreCase = true) }

    companion object {

        /**
         * Болжам күн сайын өзгереді, сондықтан ұсыныстар да өзгеруі мүмкін. Сөмкеге салынып
         * қойған зат жаңа болжамда ұсынылмаса да, тізімде қалады: пайдаланушы оны шығарып ала алады.
         */
        fun create(
            suggested: List<PackingItem>,
            packedSuggestions: Set<PackingItem>,
            own: List<PackingEntry.Own>,
        ): PackingChecklist {
            val visible = PackingItem.entries.filter { it in suggested || it in packedSuggestions }
            return PackingChecklist(
                visible.map { PackingEntry.Suggested(it, isPacked = it in packedSuggestions) } + own,
            )
        }
    }
}
