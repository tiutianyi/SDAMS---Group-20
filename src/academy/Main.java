package academy;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import academy.data.DataStore;
import academy.instructor.CancelledSessionStore;
import academy.login.AuthService;
import academy.login.LoginFrame;

/**
 * Start here. Loads all data and shows the login screen.
 * After login, each user only sees the window of their own role.
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        DataStore.load();
        CancelledSessionStore.load();
        AuthService.load();

        SwingUtilities.invokeLater(Main::showLauncher);
    }

    /** Shows the login screen (at start-up and after Logout). */
    public static void showLauncher() {
        LoginFrame.open();
    }
}
