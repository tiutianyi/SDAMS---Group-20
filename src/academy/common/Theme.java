package academy.common;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/**
 * Team colour palette and fonts (same values as the CSS variables).
 */
public final class Theme {

    private Theme() { }

    public static final Color MAIN_BLUE = hsl(225, 94, 67);
    public static final Color DARKER_MAIN_BLUE = hsl(225, 100, 40);
    public static final Color DARK_BLUE = hsl(237, 52, 36);
    public static final Color DARKER_BLUE = hsl(240, 60, 20);
    public static final Color LIGHT_BLUE = hsl(220, 100, 90);

    public static final Color WHITE = hsl(0, 0, 100);
    public static final Color BLACK = hsl(0, 0, 12);
    public static final Color GRAY = hsl(228, 11, 46);
    public static final Color BLUE_GRAY = hsl(226, 28, 73);

    /* status colours */
    public static final Color PRESENT = hsl(145, 55, 38);
    public static final Color PRESENT_BG = hsl(145, 55, 92);
    public static final Color ABSENT = hsl(0, 70, 48);
    public static final Color ABSENT_BG = hsl(0, 80, 94);
    public static final Color LATE = hsl(35, 90, 42);
    public static final Color LATE_BG = hsl(40, 100, 91);
    public static final Color ROW_HOVER = hsl(220, 100, 97);

    private static final String FONT_NAME = pickFont();

    private static String pickFont() {
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String wanted : new String[] { "Poppins", "Segoe UI", "Helvetica Neue", "Arial" }) {
            if (Arrays.asList(installed).contains(wanted)) return wanted;
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int size) { return new Font(FONT_NAME, Font.PLAIN, size); }
    public static Font bold(int size) { return new Font(FONT_NAME, Font.BOLD, size); }

    /** Font for symbols such as stars (Java's built-in Dialog font can always show them). */
    public static Font symbol(int size) { return new Font(Font.DIALOG, Font.PLAIN, size); }

    /** Converts HSL (degrees, %, %) to a Java Color. */
    public static Color hsl(float h, float s, float l) {
        s /= 100f; l /= 100f;
        float c = (1 - Math.abs(2 * l - 1)) * s;
        float x = c * (1 - Math.abs((h / 60f) % 2 - 1));
        float m = l - c / 2;
        float r, g, b;
        if (h < 60) { r = c; g = x; b = 0; }
        else if (h < 120) { r = x; g = c; b = 0; }
        else if (h < 180) { r = 0; g = c; b = x; }
        else if (h < 240) { r = 0; g = x; b = c; }
        else if (h < 300) { r = x; g = 0; b = c; }
        else { r = c; g = 0; b = x; }
        return new Color(Math.round((r + m) * 255), Math.round((g + m) * 255), Math.round((b + m) * 255));
    }

    /** Text colour for a status word, e.g. Present / Absent / Late / Booked. */
    public static Color statusFg(String status) {
        switch (status) {
            case "Present": case "Completed": case "Paid": case "Taken": case "Resolved": case "Good": return PRESENT;
            case "Absent": case "Cancelled": case "Full": case "Damaged": case "LowStock": return ABSENT;
            case "Late": case "Unpaid": case "No Refund": case "NoRefund": case "NotTaken": case "Pending": case "Fair": return LATE;
            case "Booked": case "Upcoming": case "InProgress": return DARKER_MAIN_BLUE;
            case "Refunded": case "Refund": return DARK_BLUE;
            default: return GRAY;
        }
    }

    /** Background colour for a status badge. */
    public static Color statusBg(String status) {
        switch (status) {
            case "Present": case "Completed": case "Paid": case "Taken": case "Resolved": case "Good": return PRESENT_BG;
            case "Absent": case "Cancelled": case "Full": case "Damaged": case "LowStock": return ABSENT_BG;
            case "Late": case "Unpaid": case "No Refund": case "NoRefund": case "NotTaken": case "Pending": case "Fair": return LATE_BG;
            case "Booked": return LIGHT_BLUE;
            default: return LIGHT_BLUE;
        }
    }
}
