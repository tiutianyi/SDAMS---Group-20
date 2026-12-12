package academy.common;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Footer pages: About Us, Help & Support, Privacy Policy, Terms & Conditions.
 * Opened from the footer links on every window (and on the login screen).
 */
public final class InfoPages {

    private InfoPages() { }

    public static final String ABOUT = "About Us";
    public static final String HELP = "Help & Support";
    public static final String PRIVACY = "Privacy Policy";
    public static final String TERMS = "Terms & Conditions";
    public static final String[] ALL = { ABOUT, HELP, PRIVACY, TERMS };

    private static final String CONTACT_EMAIL = "support@ironshield-academy.com.my";
    private static final String CONTACT_PHONE = "+60 3-8996 1000";
    private static final String UPDATED = "December 2026";

    /** A clickable footer link (underlines on hover, opens the page). */
    public static JLabel link(String page, Color colour, int size) {
        JLabel l = new JLabel(page);
        l.setFont(Theme.font(size));
        l.setForeground(colour);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.setToolTipText("Open " + page);
        l.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { show(l, page); }
            @Override public void mouseEntered(MouseEvent e) { l.setText("<html><u>" + page.replace("&", "&amp;") + "</u></html>"); }
            @Override public void mouseExited(MouseEvent e) { l.setText(page); }
        });
        return l;
    }

    /** Row of the four links separated by "|". */
    public static JPanel linkRow(Color colour, int size, int align) {
        JPanel row = new JPanel(new FlowLayout(align, 6, 0));
        row.setOpaque(false);
        for (int i = 0; i < ALL.length; i++) {
            if (i > 0) {
                JLabel sep = new JLabel("|");
                sep.setFont(Theme.font(size));
                sep.setForeground(colour);
                row.add(sep);
            }
            row.add(link(ALL[i], colour, size));
        }
        return row;
    }

    /** Opens one of the pages in a scrollable window. */
    public static void show(Component parent, String page) {
        JEditorPane text = new JEditorPane("text/html", html(page));
        text.setEditable(false);
        text.setCaretPosition(0);
        text.setBorder(new EmptyBorder(4, 6, 4, 6));
        JScrollPane sp = new JScrollPane(text);
        sp.setBorder(BorderFactory.createLineBorder(Theme.LIGHT_BLUE));
        sp.setPreferredSize(new Dimension(640, 460));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        SwingUtilities.invokeLater(() -> sp.getVerticalScrollBar().setValue(0));

        JButton close = UI.button("Close", UI.Kind.SECONDARY);
        JDialog d = UI.dialog(parent, page, sp, close);
        close.addActionListener(e -> d.dispose());
        d.setVisible(true);
    }

    /* ============================ page content ============================ */

    private static String html(String page) {
        String css = "<style>"
                + "body{font-family:" + Theme.font(13).getFamily() + ",sans-serif;font-size:11px;color:#1f1f1f;margin:6px;}"
                + "h2{color:#1a1a52;font-size:15px;margin:14px 0 4px 0;}"
                + "h3{color:#2b2f8a;font-size:12px;margin:10px 0 2px 0;}"
                + "p{margin:4px 0 6px 0;} li{margin-bottom:3px;}"
                + ".muted{color:#6b7080;font-size:10px;}"
                + "td{padding:3px 8px 3px 0;vertical-align:top;}"
                + "</style>";
        String body;
        switch (page) {
            case ABOUT: body = about(); break;
            case HELP: body = help(); break;
            case PRIVACY: body = privacy(); break;
            default: body = terms();
        }
        return "<html><head>" + css + "</head><body>" + body + "</body></html>";
    }

    private static String about() {
        return "<h2>About " + Brand.NAME + "</h2>"
                + "<p><b>" + Brand.NAME + "</b> is a martial arts and personal safety training centre. We help people of all ages and "
                + "fitness levels build confidence, discipline and practical self-defence skills in a safe, supportive environment.</p>"

                + "<h3>Our Mission</h3>"
                + "<p>To make self-defence training accessible to everyone, taught by qualified instructors with a focus on safety, "
                + "respect and real-world skills.</p>"

                + "<h3>Our Vision</h3>"
                + "<p>A community where every person feels confident and able to protect themselves and others.</p>"

                + "<h3>Disciplines We Offer</h3>"
                + "<ul><li><b>Karate</b> - strikes, blocks, kata and discipline</li>"
                + "<li><b>Muay Thai</b> - stand-up striking with elbows and knees</li>"
                + "<li><b>Taekwondo</b> - fast kicking techniques and sparring</li>"
                + "<li><b>Krav Maga</b> - practical self-defence for real-life situations</li></ul>"

                + "<h3>Why Train With Us</h3>"
                + "<ul><li>Certified, experienced instructors</li>"
                + "<li>Small class sizes with limited seats per session</li>"
                + "<li>Flexible pay-per-session booking - no long contracts</li>"
                + "<li>Clean, well-maintained training rooms and equipment</li>"
                + "<li>Attendance tracking and monthly progress statistics</li></ul>"

                + "<h3>Our Name and Logo</h3>"
                + "<p><b>IronShield</b> stands for strength and protection. Our logo shows a strong man flexing, with a shield on "
                + "his chest - the strength, confidence and protection every student builds with us.</p>"

                + "<h3>About This System</h3>"
                + "<p>The Self Defence Academy Management System (SDAMS) lets managers, administrators, instructors, students, "
                + "attendance officers and facilities officers manage classes, bookings, payments, attendance, ratings and "
                + "facilities in one place.</p>"

                + "<h3>Contact Us</h3>"
                + "<table><tr><td><b>Address</b></td><td>" + Brand.NAME + ", Technology Park Malaysia, Bukit Jalil, 57000 Kuala Lumpur</td></tr>"
                + "<tr><td><b>Phone</b></td><td>" + CONTACT_PHONE + "</td></tr>"
                + "<tr><td><b>Email</b></td><td>" + CONTACT_EMAIL + "</td></tr>"
                + "<tr><td><b>Hours</b></td><td>Monday - Friday 9:00 AM - 10:00 PM, Saturday - Sunday 8:00 AM - 6:00 PM</td></tr></table>";
    }

    private static String help() {
        return "<h2>Help &amp; Support</h2>"
                + "<p>Find answers to common questions below. If you still need help, contact us using the details at the bottom.</p>"

                + "<h3>Logging In</h3>"
                + "<ul><li>Log in with your username (for example your Student ID such as <b>S001</b>, Instructor ID such as "
                + "<b>I001</b>, or staff ID) and your password.</li>"
                + "<li>New accounts start with an initial password given by the academy. Please change it the first time you log in.</li>"
                + "<li>Use <b>Change Password</b> on the login screen to update your password at any time.</li>"
                + "<li>After 5 wrong attempts the account is locked for 60 seconds.</li>"
                + "<li><b>Forgot your password?</b> Contact the Administrator to have it reset.</li></ul>"

                + "<h3>Students</h3>"
                + "<ul><li><b>Book a class:</b> Book Classes &gt; select a session &gt; Pay &amp; Book. You must pay and upload a "
                + "picture of your receipt before the booking is confirmed.</li>"
                + "<li><b>Pay for several sessions:</b> in the Pay &amp; Book window, tick several sessions of the class and pay once.</li>"
                + "<li><b>Receipt picture:</b> JPG, PNG, GIF or BMP, maximum 5 MB.</li>"
                + "<li><b>Reschedule / change class:</b> Book Classes &gt; My Bookings, or Manage Payment. Move a paid booking to "
                + "another session, or to another class of the same or lower price, any time before the class starts. "
                + "No extra payment is needed.</li>"
                + "<li><b>Cancel a booking:</b> possible before the class starts, but bookings are <b>non-refundable</b>. "
                + "Use Reschedule / Change Class instead if you cannot attend.</li>"
                + "<li><b>Class cancelled by the instructor:</b> your booking is cancelled and refunded automatically, and you are "
                + "told the next time you log in.</li>"
                + "<li><b>Rate an instructor:</b> Instructor Rating &gt; + Add Rating. Only classes you attended (marked Present or "
                + "Late) can be rated, once per class.</li>"
                + "<li><b>Monthly Statistics</b> shows how many classes you attended each month.</li></ul>"

                + "<h3>Instructors</h3>"
                + "<ul><li>Add, edit or delete your classes in <b>Manage Class Schedule</b>.</li>"
                + "<li>Cancel a single session (for example when you are unwell) with a reason. Booked students are refunded.</li>"
                + "<li>Report broken equipment or room problems in <b>Issue Facility Problem</b>.</li></ul>"

                + "<h3>Staff</h3>"
                + "<ul><li><b>Attendance Officer:</b> add students and take attendance (Present / Absent / Late) for each session.</li>"
                + "<li><b>Facilities Officer:</b> manage equipment and update the status of reported facility problems.</li>"
                + "<li><b>Administrator:</b> manage staff, students and payment records.</li>"
                + "<li><b>Manager:</b> manage administrators and view staff and revenue reports.</li></ul>"

                + "<h3>Troubleshooting</h3>"
                + "<ul><li>If the program shows old or wrong data, close it and open it again.</li>"
                + "<li>Make sure the <b>data</b> folder is next to the program and not set to read-only.</li></ul>"

                + "<h3>Contact Support</h3>"
                + "<table><tr><td><b>Email</b></td><td>" + CONTACT_EMAIL + "</td></tr>"
                + "<tr><td><b>Phone</b></td><td>" + CONTACT_PHONE + "</td></tr>"
                + "<tr><td><b>Front desk</b></td><td>Monday - Friday 9:00 AM - 10:00 PM, Saturday - Sunday 8:00 AM - 6:00 PM</td></tr></table>"
                + "<p class='muted'>We usually reply to emails within 1 working day.</p>";
    }

    private static String privacy() {
        return "<h2>Privacy Policy</h2>"
                + "<p class='muted'>Last updated: " + UPDATED + "</p>"
                + "<p>" + Brand.NAME + " respects your privacy. This policy explains what personal data the " + Brand.SYSTEM_NAME + " "
                + "collects, why, and how it is protected, in line with Malaysia's Personal Data Protection "
                + "Act 2010 (PDPA).</p>"

                + "<h3>1. Data We Collect</h3>"
                + "<ul><li><b>Account details:</b> name, ID, username, phone number and email.</li>"
                + "<li><b>Class records:</b> bookings, class enrolments and attendance (Present / Absent / Late).</li>"
                + "<li><b>Payment records:</b> amounts, payment method, dates, reference numbers and the receipt pictures you upload. "
                + "We do not store card numbers or online banking passwords.</li>"
                + "<li><b>Feedback:</b> instructor ratings and comments.</li>"
                + "<li><b>Facility reports</b> submitted by instructors.</li></ul>"

                + "<h3>2. Why We Use Your Data</h3>"
                + "<ul><li>To manage your classes, bookings and attendance.</li>"
                + "<li>To process payments, refunds and to check proof of payment.</li>"
                + "<li>To improve our classes and instructors using ratings and statistics.</li>"
                + "<li>To keep our facilities safe and well maintained.</li></ul>"

                + "<h3>3. Who Can See Your Data</h3>"
                + "<p>Access is role-based. Each user only sees what their role needs:</p>"
                + "<ul><li>Students see only their own bookings, payments, ratings and statistics.</li>"
                + "<li>Instructors see their own classes, bookings and the ratings they receive.</li>"
                + "<li>Attendance Officers see student and attendance records.</li>"
                + "<li>Administrators and the Manager see records needed to run the academy.</li></ul>"
                + "<p>We do not sell or share your personal data with third parties, unless required by law.</p>"

                + "<h3>4. How We Protect Your Data</h3>"
                + "<ul><li>Every user must log in with a username and password.</li>"
                + "<li>Passwords are stored only as salted, hashed values - never as plain text.</li>"
                + "<li>Accounts are locked for a short time after repeated wrong passwords.</li>"
                + "<li>Data is stored in the academy's own system files and is not uploaded to the internet by the system.</li></ul>"

                + "<h3>5. How Long We Keep Data</h3>"
                + "<p>Records are kept while you are an active member and as long as needed for accounting and legal purposes. "
                + "When a student is removed by the Administrator, their linked bookings, payments, attendance and ratings are deleted.</p>"

                + "<h3>6. Your Rights</h3>"
                + "<ul><li>Ask to see the personal data we hold about you.</li>"
                + "<li>Ask us to correct data that is wrong or out of date.</li>"
                + "<li>Ask us to delete your account and data when you leave the academy.</li></ul>"

                + "<h3>7. Contact</h3>"
                + "<p>For privacy questions or requests, email <b>" + CONTACT_EMAIL + "</b> or call " + CONTACT_PHONE + ".</p>";
    }

    private static String terms() {
        return "<h2>Terms &amp; Conditions</h2>"
                + "<p class='muted'>Last updated: " + UPDATED + "</p>"
                + "<p>By using the " + Brand.SYSTEM_NAME + " and attending our classes, you agree to these terms.</p>"

                + "<h3>1. Accounts</h3>"
                + "<ul><li>Keep your username and password private. You are responsible for all activity under your account.</li>"
                + "<li>Change your initial password the first time you log in.</li>"
                + "<li>Tell the academy immediately if you think someone else has used your account.</li></ul>"

                + "<h3>2. Booking and Payment</h3>"
                + "<ul><li>Classes are charged <b>per session</b>. The price is shown before you pay.</li>"
                + "<li>A booking is only confirmed after payment and upload of a valid receipt picture.</li>"
                + "<li>Uploading a fake or altered receipt is not allowed and may lead to the booking being cancelled and the account suspended.</li>"
                + "<li>Seats are limited and given on a first-come, first-served basis.</li></ul>"

                + "<h3>3. Rescheduling, Cancellation and Refunds</h3>"
                + "<ul><li>You may reschedule or cancel a booking any time <b>before the class starts</b>.</li>"
                + "<li><b>Bookings are non-refundable.</b> If you cancel a booking, the payment is not refunded.</li>"
                + "<li>Before the class starts, you may change a paid booking to another session, or to another class of the "
                + "same or lower price, at no extra cost. The price difference is not refunded.</li>"
                + "<li>Bookings cannot be changed or cancelled once the class has started. Missed classes are not refunded.</li>"
                + "<li>If the academy or instructor cancels a session, your booking is cancelled and fully refunded automatically.</li></ul>"

                + "<h3>4. Health and Safety</h3>"
                + "<ul><li>Tell your instructor about any injury or medical condition before class.</li>"
                + "<li>Follow your instructor's instructions and use protective equipment where required.</li>"
                + "<li>Training involves physical contact and some risk of injury. You take part at your own risk, except where the "
                + "academy has been negligent.</li></ul>"

                + "<h3>5. Conduct</h3>"
                + "<ul><li>Treat instructors, staff and other students with respect.</li>"
                + "<li>Techniques learned must only be used for self-defence.</li>"
                + "<li>The academy may refuse or cancel bookings for anyone who breaks these rules.</li></ul>"

                + "<h3>6. Ratings and Feedback</h3>"
                + "<p>Ratings must be honest and respectful. Offensive comments may be removed.</p>"

                + "<h3>7. Changes to These Terms</h3>"
                + "<p>We may update these terms. The date at the top shows the latest version.</p>"

                + "<h3>8. Contact</h3>"
                + "<p>Questions about these terms: <b>" + CONTACT_EMAIL + "</b> or " + CONTACT_PHONE + ".</p>";
    }
}
