
package academy.instructor;

import java.awt.*;
import java.util.Arrays;

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import academy.Main;
import academy.common.Theme;
import academy.data.DataStore;
import academy.model.Instructor;

public class InstructorLoginFrame extends JFrame {

    private JTextField idField;
    private JPasswordField passwordField;
    private JCheckBox showPassword;

    private final char defaultEchoChar = '\u2022';

    private static final Color BACK_COLOR =
            new Color(75, 75, 75);

    public InstructorLoginFrame() {

        setTitle("SDAMS - Instructor Login");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(760, 720);
        setMinimumSize(new Dimension(600, 620));
        setLocationRelativeTo(null);

        // Main background
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(Theme.LIGHT_BLUE);
        root.setBorder(new EmptyBorder(20, 35, 25, 35));

        // =================================
        // Back Button
        // =================================

        JButton backButton = new JButton("\u2190  Back");

        backButton.setFont(new Font("Arial", Font.BOLD, 17));
        backButton.setForeground(new Color(75, 75, 75));

        backButton.setContentAreaFilled(false);
        backButton.setBorderPainted(false);
        backButton.setFocusPainted(false);
        backButton.setOpaque(false);

        backButton.setPreferredSize(new Dimension(120, 42));
        backButton.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        backButton.addActionListener(e -> {
            dispose();
            Main.showLauncher();
        });

        // Add Back button to top-left
        GridBagConstraints backGbc = new GridBagConstraints();

        backGbc.gridx = 0;
        backGbc.gridy = 0;
        backGbc.weightx = 1;
        backGbc.anchor = GridBagConstraints.WEST;
        backGbc.fill = GridBagConstraints.NONE;
        backGbc.insets = new Insets(0, 0, 15, 0);

        root.add(backButton, backGbc);

        // =================================
        // Main Login Card
        // =================================

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.WHITE);
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(42, 48, 35, 48));
        card.setPreferredSize(new Dimension(470, 590));

        // Logo
        JLabel logo = new JLabel("SD", SwingConstants.CENTER) {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setColor(Theme.MAIN_BLUE);

                g2.fillRoundRect(
                        0, 0, getWidth(), getHeight(), 18, 18
                );

                g2.dispose();
                super.paintComponent(g);
            }
        };

        logo.setPreferredSize(new Dimension(68, 68));
        logo.setMaximumSize(new Dimension(68, 68));
        logo.setForeground(Theme.WHITE);
        logo.setFont(Theme.bold(29));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Title
        JLabel title = new JLabel("Self Defence Academy");
        title.setFont(Theme.bold(23));
        title.setForeground(Theme.DARKER_BLUE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("INSTRUCTOR PORTAL");
        subtitle.setFont(Theme.bold(12));
        subtitle.setForeground(Theme.GRAY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Form panel
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.WHITE);
        form.setOpaque(true);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.setMaximumSize(new Dimension(370, 300));

        GridBagConstraints gbc = new GridBagConstraints();

        gbc.gridx = 0;
        gbc.gridwidth = 1;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 8, 0);

        // Instructor ID
        JLabel idLabel = createLabel("Instructor ID");

        gbc.gridy = 0;
        form.add(idLabel, gbc);

        idField = new JTextField();
        styleField(idField);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 22, 0);
        form.add(idField, gbc);

        // Password
        JLabel passwordLabel = createLabel("Password");

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 8, 0);
        form.add(passwordLabel, gbc);

        passwordField = new JPasswordField();
        styleField(passwordField);
        passwordField.setEchoChar(defaultEchoChar);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 8, 0);
        form.add(passwordField, gbc);

        // Show password
        showPassword = new JCheckBox("Show password");

        showPassword.setFont(Theme.font(12));
        showPassword.setForeground(Theme.GRAY);
        showPassword.setBackground(Theme.WHITE);
        showPassword.setFocusPainted(false);
        showPassword.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        showPassword.addActionListener(e -> {

            passwordField.setEchoChar(
                    showPassword.isSelected()
                            ? (char) 0
                            : defaultEchoChar
            );
        });

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 24, 0);
        form.add(showPassword, gbc);

        // Login button
        JButton loginButton = new RoundedButton("LOGIN");

        loginButton.setFont(Theme.bold(14));
        loginButton.setForeground(Theme.WHITE);
        loginButton.setPreferredSize(new Dimension(370, 48));
        loginButton.setMaximumSize(new Dimension(370, 48));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginButton.addActionListener(e -> login());

        // Footer
        JLabel footer = new JLabel(
                "Self Defence Academy Management System"
        );

        footer.setFont(Theme.font(10));
        footer.setForeground(Theme.GRAY);
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Assemble card
        card.add(logo);
        card.add(Box.createVerticalStrut(20));

        card.add(title);
        card.add(Box.createVerticalStrut(7));
        card.add(subtitle);

        card.add(Box.createVerticalStrut(40));
        card.add(form);

        card.add(Box.createVerticalStrut(5));
        card.add(loginButton);

        card.add(Box.createVerticalStrut(30));
        card.add(footer);

        // Rounded white card background
        JPanel cardWrapper = new JPanel(new BorderLayout()) {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setColor(Theme.WHITE);

                g2.fillRoundRect(
                        0, 0, getWidth(), getHeight(), 30, 30
                );

                g2.dispose();
                super.paintComponent(g);
            }
        };

        cardWrapper.setOpaque(false);
        cardWrapper.add(card, BorderLayout.CENTER);
        cardWrapper.setPreferredSize(new Dimension(470, 590));

        GridBagConstraints cardGbc = new GridBagConstraints();

        cardGbc.gridx = 0;
        cardGbc.gridy = 1;
        cardGbc.weightx = 1;
        cardGbc.weighty = 1;
        cardGbc.anchor = GridBagConstraints.CENTER;
        cardGbc.fill = GridBagConstraints.NONE;

        root.add(cardWrapper, cardGbc);

        setContentPane(root);

        getRootPane().setDefaultButton(loginButton);
    }

    // =================================
    // Create Labels
    // =================================

    private JLabel createLabel(String text) {

        JLabel label = new JLabel(text);
        label.setFont(Theme.bold(13));
        label.setForeground(Theme.BLACK);

        return label;
    }

    // =================================
    // Input Field Styling
    // =================================

    private void styleField(JTextField field) {

        field.setFont(Theme.font(14));
        field.setForeground(Theme.DARKER_BLUE);
        field.setBackground(Theme.WHITE);
        field.setOpaque(false);

        field.setBorder(new RoundedBorder());

        field.setPreferredSize(new Dimension(370, 48));
        field.setMinimumSize(new Dimension(200, 48));
    }

    // =================================
    // Login Authentication
    // =================================

    private void login() {

        String id = idField.getText().trim();
        char[] password = passwordField.getPassword();

        if (id.isEmpty() || password.length == 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter your Instructor ID and Password.",
                    "Missing Information",
                    JOptionPane.WARNING_MESSAGE
            );

            Arrays.fill(password, '\0');
            return;
        }

        try {

            Instructor instructor =
                    InstructorAuth.authenticate(id, password);

            if (instructor == null) {

                JOptionPane.showMessageDialog(
                        this,
                        "Invalid Instructor ID or Password.",
                        "Login Failed",
                        JOptionPane.ERROR_MESSAGE
                );

                passwordField.setText("");
                passwordField.requestFocus();

            } else {

                // Show the success message briefly, then continue automatically.
                JOptionPane successPane = new JOptionPane(
                        "Welcome, " + instructor.getName() + "!",
                        JOptionPane.INFORMATION_MESSAGE
                );

                JDialog successDialog = successPane.createDialog(
                        this,
                        "Login Successful"
                );

                javax.swing.Timer successTimer = new javax.swing.Timer(
                        1000,
                        e -> successDialog.dispose()
                );
                successTimer.setRepeats(false);
                successTimer.start();

                successDialog.setVisible(true);

                // Open Instructor Dashboard
                InstructorFrame dashboard =
                        new InstructorFrame(instructor);

                dashboard.setVisible(true);

                // Close Login Window
                dispose();
            }

        } finally {

            Arrays.fill(password, '\0');
        }
    }

    // =================================
    // Rounded Input Border
    // =================================

    private static class RoundedBorder extends AbstractBorder {

        @Override
        public void paintBorder(
                Component c,
                Graphics g,
                int x,
                int y,
                int width,
                int height
        ) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(Theme.BLUE_GRAY);
            g2.setStroke(new BasicStroke(1.3f));

            g2.drawRoundRect(
                    x, y, width - 1, height - 1, 20, 20
            );

            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(12, 16, 12, 16);
        }
    }

    // =================================
    // Rounded Login Button
    // =================================

    private static class RoundedButton extends JButton {

        RoundedButton(String text) {

            super(text);

            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);

            setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            Color background = Theme.MAIN_BLUE;

            if (getModel().isPressed()) {
                background = Theme.DARKER_MAIN_BLUE;
            } else if (getModel().isRollover()) {
                background = Theme.DARK_BLUE;
            }

            g2.setColor(background);

            g2.fillRoundRect(
                    0, 0, getWidth(), getHeight(), 18, 18
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    // =================================
    // Standalone Testing
    // =================================

    public static void main(String[] args) {

        DataStore.load();
        CancelledSessionStore.load();

        SwingUtilities.invokeLater(() -> {
            new InstructorLoginFrame().setVisible(true);
        });
    }
}
