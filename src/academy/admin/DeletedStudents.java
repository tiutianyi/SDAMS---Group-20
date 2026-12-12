package academy.admin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import academy.data.DataStore;
import academy.model.Student;

/**
 * Remembers the names of deleted students (data/deleted_students.txt, "id|name").
 * Their payment records are kept for the revenue figures, so the Payment Records page
 * can still show who paid, e.g. "VICTOR THAM (deleted)".
 */
public final class DeletedStudents {

    private static final Path FILE = DataStore.DATA_DIR.resolve("deleted_students.txt");
    private static Map<String, String> names;

    private DeletedStudents() { }

    private static void load() {
        if (names != null) return;
        names = new LinkedHashMap<>();
        try {
            if (Files.exists(FILE)) {
                for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                    String[] parts = line.split("\\|", 2);
                    if (parts.length == 2 && !parts[0].trim().isEmpty()) names.put(parts[0].trim(), parts[1].trim());
                }
            }
        } catch (IOException e) {
            System.err.println("Could not read " + FILE + ": " + e.getMessage());
        }
    }

    /** Call when a student is deleted. */
    public static void remember(Student student) {
        load();
        names.put(student.getId(), student.getName().replace("|", " "));
        List<String> lines = new ArrayList<>();
        names.forEach((id, name) -> lines.add(id + "|" + name));
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not save " + FILE + ": " + e.getMessage());
        }
    }

    /** True when the ID belongs to a student who is no longer in the system. */
    public static boolean isDeleted(String studentId) {
        return DataStore.students.stream().noneMatch(s -> s.getId().equals(studentId));
    }

    /** The student's name, or their old name marked "(deleted)" if they were removed. */
    public static String nameOf(String studentId) {
        if (!isDeleted(studentId)) return DataStore.student(studentId).getName();
        load();
        String old = names.get(studentId);
        return old == null ? "Deleted student" : old + " (deleted)";
    }
}
