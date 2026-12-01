package com.group.floodwarning.notification.sender;

import java.util.Objects;
import java.util.function.Consumer;

public final class UiNotificationSender implements NotificationSender {
    private final Consumer<String> display;

    public UiNotificationSender(Consumer<String> display) {
        this.display = Objects.requireNonNull(display);
    }

    @Override
    public void send(String recipientEmail, String subject, String message) {
        display.accept(recipientEmail + " | " + subject);
    }
}