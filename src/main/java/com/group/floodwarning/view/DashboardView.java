package com.group.floodwarning.view;

import com.group.floodwarning.WaterLevel.WaterLevelScreen;
import javax.swing.*;
import java.awt.*;

/** Hosts the team's water, evacuation and notification screens after login. */
public final class DashboardView extends JPanel {
    private final JLabel status = new JLabel("Flood Warning Dashboard");
    private final CardLayout layout = new CardLayout();
    private final JPanel pages = new JPanel(layout);
    private final Runnable logout;
    private FxModulePanel modules;

    public DashboardView() {
        this(() -> {});
    }

    public DashboardView(Runnable logout) {
        super(new BorderLayout());
        this.logout = logout;

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEADING, 12, 10));
        navigation.setBackground(new Color(0x8ED0EB));
        addButton(navigation, "Water levels", this::showWaterLevels);
        addButton(navigation, "Evacuation centers", this::showEvacuationCenters);
        addButton(navigation, "Notifications", this::showNotifications);
        addButton(navigation, "Log out", this::logOut);
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(navigation.getBackground());
        header.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        header.add(status, BorderLayout.CENTER);
        header.add(navigation, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        pages.add(WaterLevelScreen.createContent(), "water");
        add(pages, BorderLayout.CENTER);
        setPreferredSize(new Dimension(1140, 650));
        setMinimumSize(new Dimension(1000, 600));
    }

    public void showStatus(String message) {
        status.setText(message);
        status.setToolTipText(message);
    }

    public void showWaterLevels() {
        layout.show(pages, "water");
    }

    public void showEvacuationCenters() {
        showModule("evacuation");
    }

    public void showNotifications() {
        showModule("notification");
    }

    private void showModule(String page) {
        if (modules == null) {
            modules = new FxModulePanel(this::showWaterLevels, this::showEvacuationCenters,
                    this::showNotifications, this::logOut);
            pages.add(modules, "modules");
        }
        layout.show(pages, "modules");
        modules.showPage(page);
    }

    private void logOut() {
        logout.run();
    }

    public void close() {
        if (modules != null) {
            modules.close();
        }
    }

    private static void addButton(JPanel panel, String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        panel.add(button);
    }
}
