
package academy;

import academy.admin.AdministratorFrame;
import academy.attendance.AttendanceOfficerFrame;
import academy.common.Theme;
import academy.common.UI;
import academy.data.DataStore;
import academy.facilities.FacilitiesOfficerFrame;
import academy.instructor.CancelledSessionStore;
import academy.instructor.InstructorLoginFrame;
import academy.manager.ManagerFrame;
import academy.model.Student;
import academy.student.StudentFrame;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Start here. Shows the role selection window.
 * Each team member's role opens its own window (its own package).
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(
                    UIManager.getSystemLookAndFeelClassName()
            );
        } catch (Exception ignored) {
        }

        DataStore.load();

        SwingUtilities.invokeLater(Main::showLauncher);
    }

    /** Role selection window (also shown after Logout). */
    public static void showLauncher() {

        JFrame f = new JFrame(
                "Self Defence Academy Management System"
        );

        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(Theme.DARKER_BLUE);
        root.setBorder(new EmptyBorder(40, 60, 40, 60));

        GridBagConstraints g = new GridBagConstraints();

        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(6, 0, 6, 0);

        JLabel title = new JLabel(
                "Self Defence Academy",
                SwingConstants.CENTER
        );

        title.setFont(Theme.bold(26));
        title.setForeground(Theme.WHITE);
        root.add(title, g);

        JLabel sub = new JLabel(
                "Choose your role to continue",
                SwingConstants.CENTER
        );

        sub.setFont(Theme.font(13));
        sub.setForeground(Theme.BLUE_GRAY);

        g.insets = new Insets(0, 0, 24, 0);
        root.add(sub, g);

        g.insets = new Insets(6, 0, 6, 0);

        // Role buttons
        JButton manager = UI.button("Manager");
        JButton administrator = UI.button("Administrator");
        JButton student = UI.button("Student");
        JButton instructor = UI.button("Instructor");
        JButton officer = UI.button("Attendance Officer");
        JButton facilities = UI.button("Facilities Officer");

        for (JButton b : new JButton[] {
                manager,
                administrator,
                student,
                instructor,
                officer,
                facilities
        }) {
            b.setFont(Theme.bold(14));
            b.setPreferredSize(new Dimension(280, 46));
            root.add(b, g);
        }

        // Student
        student.addActionListener(e -> {

            JComboBox<Student> pick = new JComboBox<>(
                    DataStore.students.toArray(new Student[0])
            );

            pick.setFont(Theme.font(13));

            int ok = JOptionPane.showConfirmDialog(
                    f,
                    pick,
                    "Log in as student",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
            );

            if (ok == JOptionPane.OK_OPTION
                    && pick.getSelectedItem() != null) {

                f.dispose();

                new StudentFrame(
                        ((Student) pick.getSelectedItem()).getId()
                ).setVisible(true);
            }
        });

        // Attendance Officer
        officer.addActionListener(e -> {

            f.dispose();

            new AttendanceOfficerFrame().setVisible(true);
        });

        // Facilities Officer
        facilities.addActionListener(e -> {

            f.dispose();

            new FacilitiesOfficerFrame().setVisible(true);
        });

        // Instructor
        instructor.addActionListener(e -> {

            f.dispose();

            CancelledSessionStore.load();

            new InstructorLoginFrame().setVisible(true);
        });

        // Administrator
        administrator.addActionListener(e -> {

            f.dispose();

            new AdministratorFrame().setVisible(true);
        });

        // Manager
        manager.addActionListener(e -> {

            f.dispose();

            new ManagerFrame().setVisible(true);
        });

        f.setContentPane(root);
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }
}
