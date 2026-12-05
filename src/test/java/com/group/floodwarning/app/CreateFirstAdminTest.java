package com.group.floodwarning.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class CreateFirstAdminTest {

    @Test
    void usersFile_defaultPath_isConfigured() {
        assertNotNull(Main.USERS_FILE);
    }
}