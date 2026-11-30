package com.example

import com.example.data.local.entity.RolePermissions
import com.example.data.local.entity.UserRole
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.DhakaTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `dhaka time five year leap year calculation is accurate`() {
        assertFalse(DhakaTime.isLeapYear(2026))
        assertFalse(DhakaTime.isLeapYear(2027))
        assertTrue(DhakaTime.isLeapYear(2028))
        assertFalse(DhakaTime.isLeapYear(2029))
        assertFalse(DhakaTime.isLeapYear(2030))

        assertEquals(28, DhakaTime.daysInMonth(2, 2026))
        assertEquals(29, DhakaTime.daysInMonth(2, 2028))
        assertEquals(31, DhakaTime.daysInMonth(1, 2027))
        assertEquals(30, DhakaTime.daysInMonth(4, 2029))
        assertEquals("Asia/Dhaka", DhakaTime.zone.id)
    }

    @Test
    fun `bangla numeral formatting converts digits properly`() {
        assertEquals("৳ ১,২৫০", AppStrings.currency(1250.0, AppLanguage.BN))
        assertEquals("৳ 1,250", AppStrings.currency(1250.0, AppLanguage.EN))
        assertEquals("২০২৮", DhakaTime.toBanglaDigits("2028"))
    }

    @Test
    fun `role based access permissions isolate resident and guard appropriately`() {
        // Super Admin has full access
        assertTrue(RolePermissions.canViewFinances(UserRole.SUPER_ADMIN))
        assertTrue(RolePermissions.canDeleteFinancialOrMasterRecords(UserRole.SUPER_ADMIN))
        assertTrue(RolePermissions.canManageUsersAndSettings(UserRole.SUPER_ADMIN))

        // Manager & Accountant
        assertTrue(RolePermissions.canManageServiceCharges(UserRole.BUILDING_MANAGER))
        assertTrue(RolePermissions.canManageServiceCharges(UserRole.ACCOUNTANT))
        assertFalse(RolePermissions.canManageUsersAndSettings(UserRole.BUILDING_MANAGER))
        assertFalse(RolePermissions.canDeleteFinancialOrMasterRecords(UserRole.ACCOUNTANT))

        // Security Guard has no financial or master record management
        assertFalse(RolePermissions.canViewFinances(UserRole.SECURITY_GUARD))
        assertFalse(RolePermissions.canViewResidentsDirectory(UserRole.SECURITY_GUARD))
        assertFalse(RolePermissions.canManageServiceCharges(UserRole.SECURITY_GUARD))

        // Resident has no financial, resident directory, or admin access
        assertFalse(RolePermissions.canViewFinances(UserRole.RESIDENT))
        assertFalse(RolePermissions.canViewResidentsDirectory(UserRole.RESIDENT))
        assertFalse(RolePermissions.canManageFloorsAndApartments(UserRole.RESIDENT))
        assertFalse(RolePermissions.canPublishNotices(UserRole.RESIDENT))
    }
}
