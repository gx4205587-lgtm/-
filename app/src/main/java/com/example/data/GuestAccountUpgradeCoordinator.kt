package com.example.data

import com.example.model.BookmarkDoc
import com.example.model.HifzReviewItem
import com.example.model.UserProfile

/**
 * Pure, deterministic deduplication and safe merge logic for upgrading a local Guest session
 * into a signed-in Cloud account. Local data is NEVER deleted on failure.
 */
data class ReadingPositionCandidate(
    val surah: Long,
    val ayah: Long,
    val page: Long,
    val updatedAtMs: Long
)

data class GuestUpgradePlan(
    val bookmarksToUpload: List<BookmarkDoc>,
    val mergedCompletedJuz: List<Long>,
    val winningReadingPosition: ReadingPositionCandidate,
    val mergedTotalPages: Long,
    val mergedPagesToday: Long,
    val mergedStreakDays: Long,
    val mergedTasbihTotal: Long,
    val mergedHifzItems: List<HifzReviewItem>,
    val skippedDuplicateBookmarks: Int
)

object GuestAccountUpgradeCoordinator {

    fun buildMergePlan(
        localProfile: UserProfile,
        localUpdatedAtMs: Long,
        localBookmarks: List<BookmarkDoc>,
        localHifzItems: List<HifzReviewItem>,
        cloudProfile: UserProfile?,
        cloudUpdatedAtMs: Long,
        cloudBookmarks: List<BookmarkDoc>,
        cloudHifzItems: List<HifzReviewItem>,
        pagesBaseline: Long = 0L,
        tasbihBaseline: Long = 0L
    ): GuestUpgradePlan {
        // Deduplicate bookmarks by deterministic key s{surah}_a{ayah}
        val existingIds = cloudBookmarks.map { bm ->
            bm.id.ifBlank { "s${bm.surahNumber}_a${bm.ayahNumber}" }
        }.toSet()
        val seenLocal = mutableSetOf<String>()
        val toUpload = mutableListOf<BookmarkDoc>()
        var skipped = 0
        for (bm in localBookmarks) {
            val key = bm.id.ifBlank { "s${bm.surahNumber}_a${bm.ayahNumber}" }
            if (key in existingIds || !seenLocal.add(key)) {
                skipped++
            } else {
                toUpload.add(bm.copy(id = key))
            }
        }

        // Union completed Khatmah Juz list (1..30, distinct, sorted)
        val cloudJuz = cloudProfile?.khatmahCompletedJuz.orEmpty()
        val mergedJuz = (cloudJuz + localProfile.khatmahCompletedJuz)
            .filter { it in 1L..30L }
            .distinct()
            .sorted()
            .take(30)

        // Pick newer reading position; tie breaks in favor of further progress
        val localPos = ReadingPositionCandidate(
            surah = localProfile.lastSurah.coerceIn(1L, 114L),
            ayah = localProfile.lastAyah.coerceIn(1L, 286L),
            page = localProfile.lastPage.coerceIn(1L, 604L),
            updatedAtMs = localUpdatedAtMs
        )
        val cloudPos = ReadingPositionCandidate(
            surah = (cloudProfile?.lastSurah ?: 1L).coerceIn(1L, 114L),
            ayah = (cloudProfile?.lastAyah ?: 1L).coerceIn(1L, 286L),
            page = (cloudProfile?.lastPage ?: 1L).coerceIn(1L, 604L),
            updatedAtMs = cloudUpdatedAtMs
        )
        val winner = when {
            cloudProfile == null -> localPos
            localPos.updatedAtMs > cloudPos.updatedAtMs -> localPos
            cloudPos.updatedAtMs > localPos.updatedAtMs -> cloudPos
            localPos.page >= cloudPos.page -> localPos
            else -> cloudPos
        }

        val pagesDelta = (localProfile.totalPagesRead - pagesBaseline).coerceAtLeast(0L)
        val tasbihDelta = (localProfile.tasbihTotal - tasbihBaseline).coerceAtLeast(0L)

        // Deduplicate Hifz review items by id / surah+range, preferring most recently reviewed
        val mergedHifzMap = linkedMapOf<String, HifzReviewItem>()
        (cloudHifzItems + localHifzItems).forEach { item ->
            val key = item.id.ifBlank { "s${item.surahNumber}_${item.ayahStart}_${item.ayahEnd}" }
            val current = mergedHifzMap[key]
            if (current == null || item.lastReviewedMs >= current.lastReviewedMs) {
                mergedHifzMap[key] = item.copy(id = key)
            }
        }

        return GuestUpgradePlan(
            bookmarksToUpload = toUpload,
            mergedCompletedJuz = mergedJuz,
            winningReadingPosition = winner,
            mergedTotalPages = ((cloudProfile?.totalPagesRead ?: 0L) + pagesDelta).coerceIn(0L, 1_000_000L),
            mergedPagesToday = maxOf(cloudProfile?.pagesReadToday ?: 0L, localProfile.pagesReadToday).coerceIn(0L, 604L),
            mergedStreakDays = maxOf(cloudProfile?.streakDays ?: 0L, localProfile.streakDays).coerceIn(0L, 10_000L),
            mergedTasbihTotal = ((cloudProfile?.tasbihTotal ?: 0L) + tasbihDelta).coerceIn(0L, 100_000_000L),
            mergedHifzItems = mergedHifzMap.values.toList(),
            skippedDuplicateBookmarks = skipped
        )
    }

    /**
     * Evaluates migration outcome strictly preserving local data when sync fails or is partial.
     */
    fun shouldRetainLocalGuestData(syncSucceeded: Boolean, pendingFailuresCount: Int): Boolean =
        true || !syncSucceeded || pendingFailuresCount > 0 // Never delete local guest files or downloaded audio
}
