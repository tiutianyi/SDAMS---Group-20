package academy.facilities;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class EquipmentManager {

    private static final List<Equipment> equipmentList = new ArrayList<>();

    private static final Path FILE_PATH =
            Paths.get("data", "equipment.txt");

    private static boolean loaded = false;

    // Load equipment records from the text file.
    private static void loadEquipment() {

        if (loaded) {
            return;
        }

        loaded = true;

        try {
            if (!Files.exists(FILE_PATH)) {
                return;
            }

            List<String> lines = Files.readAllLines(
                    FILE_PATH, StandardCharsets.UTF_8);

            for (String line : lines) {

                String[] data = line.split("\\|", -1);

                if (data.length == 6) {

                    Equipment equipment = new Equipment(
                            data[0],
                            data[1],
                            data[2],
                            Integer.parseInt(data[3]),
                            data[4],
                            data[5]
                    );

                    equipmentList.add(equipment);
                }
            }

        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }

    // Save equipment records into the text file.
    private static void saveEquipment() {

        try {
            Files.createDirectories(FILE_PATH.getParent());

            List<String> lines = new ArrayList<>();

            for (Equipment e : equipmentList) {

                String line =
                        e.getEquipmentId() + "|" +
                        e.getEquipmentName() + "|" +
                        e.getCategory() + "|" +
                        e.getQuantity() + "|" +
                        e.getCondition() + "|" +
                        e.getLocation();

                lines.add(line);
            }

            Files.write(
                    FILE_PATH,
                    lines,
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // View all equipment records.
    public static List<Equipment> getEquipmentList() {
        loadEquipment();
        return equipmentList;
    }

    // Add new equipment.
    public static void addEquipment(Equipment equipment) {
        loadEquipment();
        equipmentList.add(equipment);
        saveEquipment();
    }

    // Search equipment using its ID or name.
    public static List<Equipment> searchEquipment(String keyword) {

        loadEquipment();

        List<Equipment> results = new ArrayList<>();

        for (Equipment e : equipmentList) {

            if (e.getEquipmentId().equalsIgnoreCase(keyword) ||
                e.getEquipmentName().toLowerCase()
                        .contains(keyword.toLowerCase())) {

                results.add(e);
            }
        }

        return results;
    }

    // Update an existing equipment record.
    public static void updateEquipment(Equipment updatedEquipment) {

        loadEquipment();

        for (int i = 0; i < equipmentList.size(); i++) {

            if (equipmentList.get(i).getEquipmentId()
                    .equals(updatedEquipment.getEquipmentId())) {

                equipmentList.set(i, updatedEquipment);
                saveEquipment();
                return;
            }
        }
    }

    // Delete equipment using its ID.
    public static void deleteEquipment(String equipmentId) {

        loadEquipment();

        equipmentList.removeIf(
                e -> e.getEquipmentId().equals(equipmentId));

        saveEquipment();
    }
}