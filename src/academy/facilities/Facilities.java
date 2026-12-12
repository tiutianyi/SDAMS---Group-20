package academy.facilities;

import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JFileChooser;
import javax.swing.table.TableModel;

import academy.common.UI;
import academy.data.DataStore;
import academy.data.Format;
import academy.model.Equipment;
import academy.model.FacilityProblem;
import academy.model.Instructor;

/** Shared lists, rules and helpers for the Facilities Officer pages. */
final class Facilities {

    private Facilities() { }

    /** Items with this quantity or less count as low stock. */
    static final int LOW_STOCK = 5;

    static final String[] CATEGORIES = {
            "Training Mats", "Protective Gear", "Striking Equipment",
            "Training Uniforms", "Training Accessories", "Fitness Equipment"
    };
    static final String[] LOCATIONS = { "Training Room A", "Training Room B", "Training Room C", "Training Room D" };
    static final String[] CONDITIONS = { "Good", "Fair", "Damaged" };
    static final String[] PROBLEM_STATUSES = { "Pending", "In Progress", "Resolved" };
    static final String[] REPORT_TYPES = {
            "Equipment", "Air Conditioning", "Lighting", "Facility / Room", "Cleanliness", "Other"
    };

    /* ---------------- equipment ---------------- */

    static boolean isLowStock(Equipment e) { return e.getQuantity() <= LOW_STOCK; }

    static boolean isDamaged(Equipment e) { return "Damaged".equalsIgnoreCase(e.getCondition()); }

    static boolean needsAttention(Equipment e) { return isLowStock(e) || isDamaged(e); }

    /** e.g. "Low Stock, Damaged" or "OK". */
    static String stockStatus(Equipment e) {
        List<String> parts = new ArrayList<>();
        if (isLowStock(e)) parts.add("Low Stock");
        if (isDamaged(e)) parts.add("Damaged");
        return parts.isEmpty() ? "OK" : String.join(", ", parts);
    }

    static Equipment equipment(String id) {
        return DataStore.equipment.stream().filter(e -> e.getEquipmentId().equals(id)).findFirst().orElse(null);
    }

    /** The categories and locations already used plus the standard ones (so old data still appears in filters). */
    static List<String> categories() { return merge(CATEGORIES, DataStore.equipment.stream().map(Equipment::getCategory)); }

    static List<String> locations() { return merge(LOCATIONS, DataStore.equipment.stream().map(Equipment::getLocation)); }

    private static List<String> merge(String[] standard, java.util.stream.Stream<String> used) {
        List<String> list = new ArrayList<>(List.of(standard));
        used.filter(v -> v != null && !v.isEmpty())
                .filter(v -> list.stream().noneMatch(x -> x.equalsIgnoreCase(v)))
                .distinct().sorted().forEach(list::add);
        return list;
    }

    /* ---------------- facility problems ---------------- */

    /** Problems that are not archived by the instructor, newest first. */
    static List<FacilityProblem> activeProblems() {
        return DataStore.facilityProblems.stream().filter(p -> !p.isDeleted())
                .sorted(Comparator.comparing(Facilities::reportedDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(FacilityProblem::getProblemId, Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    static boolean isOpen(FacilityProblem p) { return !"Resolved".equalsIgnoreCase(p.getStatus()); }

    /** The report type (the instructor page keeps it in the "location" field). */
    static String reportType(FacilityProblem p) { return Format.orDash(p.getLocation()); }

    /** "Sensei Lim Wei (I001)" instead of just the ID. */
    static String reporter(FacilityProblem p) {
        String id = p.getReportedBy();
        if (id == null || id.isEmpty()) return "-";
        Instructor i = DataStore.instructors.stream().filter(x -> x.getId().equalsIgnoreCase(id)).findFirst().orElse(null);
        return i == null ? id : i.getName() + " (" + i.getId() + ")";
    }

    static LocalDate reportedDate(FacilityProblem p) {
        try { return LocalDate.parse(p.getDateReported()); }
        catch (DateTimeParseException | NullPointerException e) { return null; }
    }

    /** "12 Dec 2026" when the stored date can be read, otherwise the text as stored. */
    static String reportedText(FacilityProblem p) {
        LocalDate d = reportedDate(p);
        return d == null ? Format.orDash(p.getDateReported()) : Format.date(d);
    }

    static long daysOpen(FacilityProblem p) {
        LocalDate d = reportedDate(p);
        return d == null ? 0 : java.time.temporal.ChronoUnit.DAYS.between(d, LocalDate.now());
    }

    /* ---------------- export ---------------- */

    /** Asks where to save, then writes the table as CSV (opens in Excel). */
    static void exportWithChooser(Component parent, TableModel model, String defaultName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export to CSV");
        chooser.setSelectedFile(new File(defaultName));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV file (opens in Excel)", "csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new File(file.getParentFile(), file.getName() + ".csv");
        if (file.exists() && !UI.confirm(parent, file.getName() + " already exists. Replace it?")) return;
        try {
            int rows = exportCsv(model, file);
            UI.info(parent, "Exported " + rows + " row(s) to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            UI.error(parent, "Could not export: " + ex.getMessage());
        }
    }

    static int exportCsv(TableModel model, File file) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder head = new StringBuilder();
        for (int c = 0; c < model.getColumnCount(); c++) head.append(c == 0 ? "" : ",").append(csv(model.getColumnName(c)));
        lines.add(head.toString());
        for (int r = 0; r < model.getRowCount(); r++) {
            StringBuilder line = new StringBuilder();
            for (int c = 0; c < model.getColumnCount(); c++) {
                line.append(c == 0 ? "" : ",").append(csv(String.valueOf(model.getValueAt(r, c))));
            }
            lines.add(line.toString());
        }
        Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
        return model.getRowCount();
    }

    private static String csv(String v) {
        return v.contains(",") || v.contains("\"") || v.contains("\n") ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }
}
