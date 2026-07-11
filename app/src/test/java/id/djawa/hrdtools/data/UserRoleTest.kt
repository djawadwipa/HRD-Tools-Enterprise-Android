package id.djawa.hrdtools.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UserRoleTest {
    @Test
    fun legacyInternalRolesRemainStaffAfterUpgrade() {
        assertEquals(UserRole.COMPANY_HRD, UserRole.fromStored("ASSESSOR"))
        assertEquals(UserRole.COMPANY_HRD, UserRole.fromStored("VIEWER"))
    }

    @Test
    fun supportedRolesAreParsedCorrectly() {
        assertEquals(UserRole.CANDIDATE, UserRole.fromStored("candidate"))
        assertEquals(UserRole.COMPANY_HRD, UserRole.fromStored("company_hrd"))
        assertEquals(UserRole.ADMIN, UserRole.fromStored("admin"))
        assertEquals(UserRole.CANDIDATE, UserRole.fromStored("unknown-role"))
    }
}
