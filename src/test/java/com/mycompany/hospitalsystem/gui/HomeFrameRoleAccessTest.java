package com.mycompany.hospitalsystem.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class HomeFrameRoleAccessTest {

    @Test
    void onlyAdministratorHasTheOverviewPanel() {
        assertTrue(HomeFrame.panelsForRole("Admin").contains("Overview"));

        for (String role : List.of("Receptionist", "Doctor", "Pharmacist", "Accountant")) {
            assertFalse(HomeFrame.panelsForRole(role).contains("Overview"), role);
        }
    }

    @Test
    void rejectsMissingOrUnsupportedRoles() {
        assertThrows(IllegalArgumentException.class,
                () -> HomeFrame.panelsForRole(null));
        assertThrows(IllegalArgumentException.class,
                () -> HomeFrame.panelsForRole("Unknown"));
    }
}
