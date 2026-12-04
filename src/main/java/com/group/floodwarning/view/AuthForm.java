package com.group.floodwarning.view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

abstract class AuthForm extends JPanel {
    private static final Color NAVY = new Color(0x052851);
    private static final Color TEAL = new Color(0x007F80);
    private static final Color ORANGE = new Color(0xF29A17);
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final int FORM_WIDTH = 360;
    private final JPanel form = new JPanel();
    private final JLabel feedback = new JLabel(" ", SwingConstants.CENTER);
    private final List<JComponent> controls = new ArrayList<>();
    private JButton defaultButton;

    AuthForm(String title) {
        super(new BorderLayout());
        setMinimumSize(new Dimension(920, 680));

        JPanel columns = new JPanel(new GridLayout(1, 2));
        columns.setBackground(Color.WHITE);
        add(columns, BorderLayout.CENTER);

        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        left.setBorder(new EmptyBorder(32, 36, 32, 36));
        left.add(form);
        columns.add(left);

        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title);
        heading.setFont(BODY_FONT.deriveFont(Font.BOLD, 30f));
        heading.setForeground(NAVY);
        addCentered(heading, 10);
        JPanel accent = new JPanel();
        accent.setBackground(ORANGE);
        accent.setMaximumSize(new Dimension(44, 4));
        accent.setPreferredSize(new Dimension(44, 4));
        addCentered(accent, 26);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(new Color(0xEAF6F7));
        right.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(0xD5E8ED)));
        JPanel branding = new JPanel();
        branding.setOpaque(false);
        branding.setLayout(new BoxLayout(branding, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel(loadLogo());
        logo.getAccessibleContext().setAccessibleName("Flood Warning Community Alert logo");
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        branding.add(logo);
        branding.add(Box.createVerticalStrut(26));
        JLabel description = new JLabel("<html><div style='text-align:center'>Community Flood<br>Early Warning System</div></html>");
        description.setFont(BODY_FONT.deriveFont(17f));
        description.setForeground(NAVY);
        description.setHorizontalAlignment(SwingConstants.CENTER);
        description.setMaximumSize(new Dimension(340, 64));
        description.setPreferredSize(new Dimension(340, 64));
        description.setAlignmentX(Component.CENTER_ALIGNMENT);
        branding.add(description);
        right.add(branding);
        columns.add(right);
    }

    final void field(String label, JTextField input) {
        JLabel caption = new JLabel(label);
        caption.setLabelFor(input);
        caption.setFont(BODY_FONT.deriveFont(Font.BOLD));
        caption.setForeground(NAVY);
        JPanel group = new JPanel(new BorderLayout(0, 5));
        group.setOpaque(false);
        group.add(caption, BorderLayout.NORTH);
        input.setPreferredSize(new Dimension(FORM_WIDTH, 32));
        input.setBackground(Color.WHITE);
        group.add(input, BorderLayout.CENTER);
        group.setMaximumSize(new Dimension(FORM_WIDTH, group.getPreferredSize().height));
        controls.add(input);
        addCentered(group, 16);
    }

    final void submit(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setUI(new BasicButtonUI());
        button.setBackground(TEAL);
        button.setForeground(Color.WHITE);
        button.setFont(BODY_FONT.deriveFont(Font.BOLD, 16f));
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, NAVY), new EmptyBorder(9, 16, 9, 16)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMaximumSize(new Dimension(FORM_WIDTH, 46));
        button.setPreferredSize(new Dimension(FORM_WIDTH, 46));
        button.addActionListener(event -> action.run());
        controls.add(button);
        addCentered(button, 8);
        defaultButton = button;

        feedback.setFont(BODY_FONT.deriveFont(13f));
        feedback.setPreferredSize(new Dimension(FORM_WIDTH, 60));
        feedback.setMaximumSize(feedback.getPreferredSize());
        feedback.getAccessibleContext().setAccessibleName("Status");
        addCentered(feedback, 4);
    }

    final void link(String label, Runnable action) {
        JButton button = new JButton("<html><u>" + label + "</u></html>");
        button.setFont(BODY_FONT);
        button.setForeground(TEAL);
        button.setContentAreaFilled(false);
        button.setBorder(new EmptyBorder(4, 6, 4, 6));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getAccessibleContext().setAccessibleName(label);
        button.addActionListener(event -> action.run());
        controls.add(button);
        addCentered(button, 3);
    }

    final void showFeedback(String message, boolean error) {
        feedback.setForeground(error ? new Color(0xB23A31) : TEAL);
        feedback.setText("<html><div style='text-align:center; width:250px'>" + message + "</div></html>");
    }

    final <T> void runTask(Callable<T> task, Consumer<T> success) {
        controls.forEach(control -> control.setEnabled(false));
        showFeedback("Processing...", false);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                controls.forEach(control -> control.setEnabled(true));
                try {
                    success.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showFeedback("The operation was interrupted. Please try again.", true);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof IllegalArgumentException) {
                        showFeedback(cause.getMessage(), true);
                    } else if (cause instanceof IOException) {
                        showFeedback("Could not read or save account data. Please try again.", true);
                    } else {
                        showFeedback("Something went wrong. Please try again.", true);
                    }
                }
            }
        }.execute();
    }

    public final JButton getDefaultButton() {
        return defaultButton;
    }

    private void addCentered(JComponent component, int gap) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(component);
        form.add(Box.createVerticalStrut(gap));
    }

    private static ImageIcon loadLogo() {
        try {
            BufferedImage image = ImageIO.read(AuthForm.class.getResource("/images/flood-warning-logo.png"));
            int width = 340;
            int height = width * image.getHeight() / image.getWidth();
            // Draw from the original pixels at the display's scale, including HiDPI.
            return new ImageIcon(image) {
                @Override
                public int getIconWidth() {
                    return width;
                }

                @Override
                public int getIconHeight() {
                    return height;
                }

                @Override
                public synchronized void paintIcon(Component component, Graphics graphics, int x, int y) {
                    Graphics2D drawing = (Graphics2D) graphics.create();
                    try {
                        drawing.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        drawing.drawImage(image, x, y, width, height, component);
                    } finally {
                        drawing.dispose();
                    }
                }
            };
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not load the Flood Warning logo.", e);
        }
    }
}
