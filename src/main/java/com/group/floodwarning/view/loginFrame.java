package com.group.floodwarning.view;

import com.group.floodwarning.controller.authController;

import javax.swing.*;

public final class loginFrame extends AuthForm {
    public loginFrame(authController controller, String message) {
        super("Welcome Back");
        JTextField email = new JTextField();
        JPasswordField password = new JPasswordField();

        field("Email Address", email);
        field("Password", password);
        submit("Login", () -> {
            String enteredEmail = email.getText();
            char[] enteredPassword = password.getPassword();
            password.setText("");
            runTask(() -> controller.login(enteredEmail, enteredPassword), controller::showDashboard);
        });

        link("Don't have an account yet? Sign up.", controller::showRegister);

        if (message != null) {
            showFeedback(message, false);
        }
    }

}
