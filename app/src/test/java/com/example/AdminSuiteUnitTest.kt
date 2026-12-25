package com.example

import com.example.model.AdminAuditLogDoc
import com.example.model.AdminMemberDoc
import com.example.model.AdminSection
import com.example.model.AdminSuiteValidator
import com.example.model.AdminUndoHelper
import com.example.model.IslamicEventDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminSuiteUnitTest {

    @Test
    fun `bootstrap admin has full access to all sections`() {
        val disabledMember = AdminMemberDoc(id = "u1", permissions = emptyList(), enabled = false)
        assertTrue(disabledMember.canAccess(AdminSection.THEMES, isBootstrapAdmin = true))
        assertEquals(AdminSection.entries.size, disabledMember.allowedSections(isBootstrapAdmin = true).size)
    }

    @Test
    fun `moderator permissions enforce per-section and enabled flag`() {
        val citiesOnly = AdminMemberDoc(
            id = "mod_1",
            permissions = listOf(AdminSection.CITIES.key),
            enabled = true
        )
        assertTrue(citiesOnly.canAccess(AdminSection.CITIES, isBootstrapAdmin = false))
        assertFalse(citiesOnly.canAccess(AdminSection.NOTIFICATIONS, isBootstrapAdmin = false))
        assertFalse(citiesOnly.canAccess(AdminSection.USERS, isBootstrapAdmin = false))

        val disabled = citiesOnly.copy(enabled = false)
        assertFalse(disabled.canAccess(AdminSection.CITIES, isBootstrapAdmin = false))

        val allAccess = AdminMemberDoc(id = "super_2", permissions = listOf("all"), enabled = true)
        assertTrue(allAccess.canAccess(AdminSection.RAMADAN_IMSAKIYAH, isBootstrapAdmin = false))
    }

    @Test
    fun `islamic event validation catches invalid hijri dates and categories`() {
        val valid = IslamicEventDoc(
            titleAr = "يوم عرفة",
            titleEn = "Day of Arafah",
            hijriMonth = 12L,
            hijriDay = 9L,
            startDate = "2027-05-16",
            category = "fasting",
            notifyBeforeDays = 1L
        )
        assertNull(AdminSuiteValidator.validateEvent(valid))
        assertNotNull(AdminSuiteValidator.validateEvent(valid.copy(hijriMonth = 13L)))
        assertNotNull(AdminSuiteValidator.validateEvent(valid.copy(hijriDay = 0L)))
        assertNotNull(AdminSuiteValidator.validateEvent(valid.copy(category = "invalid")))
        assertNotNull(AdminSuiteValidator.validateEvent(valid.copy(startDate = "16-05-2027")))
    }

    @Test
    fun `undo snapshot serializes and restores typed fields safely`() {
        val json = AdminUndoHelper.serializeSnapshot(
            mapOf(
                "nameAr" to "الشارقة",
                "latitude" to 25.3463,
                "priority" to 90L,
                "verified" to true,
                "tags" to listOf("a", "b")
            )
        )
        val parsed = AdminUndoHelper.parseSnapshot(json)
        assertNotNull(parsed)
        assertEquals("الشارقة", parsed!!["nameAr"])
        assertEquals(25.3463, parsed["latitude"] as Double, 0.0001)
        assertEquals(90L, parsed["priority"])
        assertEquals(true, parsed["verified"])
        assertEquals(listOf("a", "b"), parsed["tags"])
    }

    @Test
    fun `findLatestUndoableLog skips already undone entries`() {
        val logs = listOf(
            AdminAuditLogDoc(
                id = "log_undo",
                action = "undo_change",
                target = "undo:log_2",
                section = "cities",
                canUndo = false
            ),
            AdminAuditLogDoc(
                id = "log_2",
                action = "update_city",
                target = "ae_sharjah",
                section = "cities",
                targetCollection = "cities",
                targetDocId = "ae_sharjah",
                previousSnapshotJson = "{\"nameAr\":\"الشارقة\"}",
                canUndo = true
            ),
            AdminAuditLogDoc(
                id = "log_1",
                action = "create_event",
                target = "ashura",
                section = "calendar",
                targetCollection = "islamic_events",
                targetDocId = "ashura",
                previousSnapshotJson = AdminUndoHelper.MARKER_CREATED,
                canUndo = true
            )
        )
        val next = AdminUndoHelper.findLatestUndoableLog(logs)
        assertNotNull(next)
        assertEquals("log_1", next!!.id)
    }
}
