package com.group.floodwarning.controller;

import com.group.floodwarning.model.User;
import com.group.floodwarning.model.User.Role;
import com.group.floodwarning.repository.userRepository;
import com.group.floodwarning.service.authService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthControllerTest {

    @TempDir
    Path tempDir;

    @Test
    void registerAndLogin_viaController_succeedsWithValidDetails() throws Exception {
        userRepository repo = new userRepository(tempDir.resolve("users.txt"));
        authService service = new authService(repo);
        authController controller = new authController(service);

        controller.registerResident(
                "Nadia",
                "nadia@example.com",
                "SecretPass123!".toCharArray(),
                "SecretPass123!".toCharArray()
        );

        User loggedIn = controller.login(
                "nadia@example.com",
                "SecretPass123!".toCharArray(),
                Role.RESIDENT
        );

        assertAll(
                () -> assertEquals("Nadia", loggedIn.name()),
                () -> assertEquals("nadia@example.com", loggedIn.email()),
                () -> assertEquals(Role.RESIDENT, loggedIn.role()),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> controller.login("nadia@example.com", "WrongPass123!".toCharArray(), Role.RESIDENT))
        );
    }
}