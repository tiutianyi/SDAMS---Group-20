
package academy.instructor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CancelledSessionStore {

    private static final Path FILE =
            Paths.get("data", "cancelled_sessions.txt");

    private static final Map<String, String> cancelledSessions =
            new LinkedHashMap<>();

    private CancelledSessionStore() {
    }

    // Load cancellation records from file
    public static void load() {

        cancelledSessions.clear();

        if (!Files.exists(FILE)) {
            return;
        }

        try {

            for (String line :
                    Files.readAllLines(FILE, StandardCharsets.UTF_8)) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] fields = line.split("\\|", -1);

                if (fields.length >= 2) {

                    String key = fields[0] + "|" + fields[1];

                    String reason = fields.length >= 3
                            ? fields[2]
                            : "";

                    cancelledSessions.put(key, reason);
                }
            }

        } catch (IOException e) {

            System.err.println(
                    "Could not load cancelled sessions: " + e.getMessage()
            );
        }
    }

    // Check whether a particular class session is cancelled
    public static boolean isCancelled(
            String classId,
            LocalDate date
    ) {

        String key = classId + "|" + date;

        return cancelledSessions.containsKey(key);
    }

    // Get cancellation reason
    public static String getReason(
            String classId,
            LocalDate date
    ) {

        String key = classId + "|" + date;

        return cancelledSessions.getOrDefault(key, "");
    }

    // Cancel a particular session
    public static void cancel(
            String classId,
            LocalDate date,
            String reason
    ) {

        String key = classId + "|" + date;

        cancelledSessions.put(key, clean(reason));

        save();
    }

    // Restore a cancelled session
    public static void restore(
            String classId,
            LocalDate date
    ) {

        String key = classId + "|" + date;

        cancelledSessions.remove(key);

        save();
    }

    // Save all cancellation records
    private static void save() {

        try {

            Files.createDirectories(FILE.getParent());

            java.util.List<String> lines =
                    new java.util.ArrayList<>();

            for (Map.Entry<String, String> entry :
                    cancelledSessions.entrySet()) {

                lines.add(
                        entry.getKey() + "|" + entry.getValue()
                );
            }

            Files.write(
                    FILE,
                    lines,
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {

            System.err.println(
                    "Could not save cancelled sessions: " + e.getMessage()
            );
        }
    }

    private static String clean(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("|", "/")
                .replace("\n", " ")
                .replace("\r", " ");
    }
}
