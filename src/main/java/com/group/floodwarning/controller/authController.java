package com.group.floodwarning.controller;

import com.group.floodwarning.model.User;
import com.group.floodwarning.model.User.Role;
import com.group.floodwarning.service.authService;
import com.group.floodwarning.view.DashboardView;
import com.group.floodwarning.view.loginFrame;
import com.group.floodwarning.view.registerFrame;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JButton;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Arrays;

public final class authController {
    private final authService service;
    private JFrame window;
    private JPanel currentView;

    public authController(authService service) {
        this.service = service;
    }

    public void showResidentLogin() {
        showLogin(Role.RESIDENT, null);
    }

    public void showAdminLogin() {
        showLogin(Role.ADMIN, null);
    }

    public void showRegister() {
        registerFrame view = new registerFrame(this);
        changeView(view, view.getDefaultButton());
    }

    public void showRegistrationSuccess() {
        showLogin(Role.RESIDENT, "Registration is successful!");
    }

    public void registerResident(String name, String email, char[] password, char[] confirmation)
            throws IOException {
        try {
            service.registerResident(name, email, password, confirmation);
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    public User login(String email, char[] password, Role role) throws IOException {
        try {
            return service.login(email, password, role);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public void showDashboard(User user) {
        DashboardView view = new DashboardView(this::showResidentLogin);
        DashboardController dashboard = new DashboardController(view);
        dashboard.showMessage("Welcome, " + user.name() + " (" + user.role() + ")");
        changeView(view, null);
    }

    private void showLogin(Role role, String message) {
        loginFrame view = new loginFrame(this, role, message);
        changeView(view, view.getDefaultButton());
    }

    private void changeView(JPanel nextView, JButton defaultButton) {
        if (window == null) {
            window = new JFrame("Community Flood Early Warning");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setMinimumSize(new Dimension(1000, 680));
            window.setSize(1140, 720);
            window.setLocationRelativeTo(null);
            window.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent event) {
                    closeCurrentPage();
                }
            });
        }
        closeCurrentPage();
        currentView = nextView;
        window.setContentPane(nextView);
        window.getRootPane().setDefaultButton(defaultButton);
        window.revalidate();
        window.repaint();
        window.setVisible(true);
    }

    private void closeCurrentPage() {
        if (currentView instanceof DashboardView dashboard) {
            dashboard.close();
        }
    }
}
