package com.group.floodwarning.notification.sender;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UiNotificationSenderTest {
    @Test
    void send_validAlert_showsRecipientAndSubject() {
        List<String> shown = new ArrayList<>();
        new UiNotificationSender(shown::add).send("a@b.com", "Flood DANGER alert: Klang", "body");
        assertEquals(List.of("a@b.com | Flood DANGER alert: Klang"), shown);
    }

    @Test
    void constructor_nullDisplay_throwsNullPointer() {
        assertThrows(NullPointerException.class, () -> new UiNotificationSender(null));
    }
}