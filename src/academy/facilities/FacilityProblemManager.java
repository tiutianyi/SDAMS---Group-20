package academy.facilities;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class FacilityProblemManager {

    private static final List<FacilityProblem> problemList =
            new ArrayList<>();

    private static final Path FILE_PATH =
            Paths.get("data", "facility_problems.txt");

    private static boolean loaded = false;

    // Load facility problems from the text file.
    private static void loadProblems() {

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

                    FacilityProblem problem = new FacilityProblem(
                            data[0],
                            data[1],
                            data[2],
                            data[3],
                            data[4],
                            data[5]
                    );

                    problemList.add(problem);
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Save facility problems into the text file.
    private static void saveProblems() {

        try {
            Files.createDirectories(FILE_PATH.getParent());

            List<String> lines = new ArrayList<>();

            for (FacilityProblem p : problemList) {

                String line =
                        p.getProblemId() + "|" +
                        p.getDescription() + "|" +
                        p.getLocation() + "|" +
                        p.getReportedBy() + "|" +
                        p.getDateReported() + "|" +
                        p.getStatus();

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

    // View all facility problems.
    public static List<FacilityProblem> getProblemList() {
        loadProblems();
        return problemList;
    }

    // Search problems using ID, description or location.
    public static List<FacilityProblem> searchProblems(String keyword) {

        loadProblems();

        List<FacilityProblem> results = new ArrayList<>();

        for (FacilityProblem p : problemList) {

            if (p.getProblemId().equalsIgnoreCase(keyword) ||
                p.getDescription().toLowerCase()
                        .contains(keyword.toLowerCase()) ||
                p.getLocation().toLowerCase()
                        .contains(keyword.toLowerCase())) {

                results.add(p);
            }
        }

        return results;
    }

    // Add a new problem record.
    public static void addProblem(FacilityProblem problem) {

        loadProblems();

        problemList.add(problem);
        saveProblems();
    }

    // Update an existing problem record.
    public static void updateProblem(FacilityProblem updatedProblem) {

        loadProblems();

        for (int i = 0; i < problemList.size(); i++) {

            if (problemList.get(i).getProblemId()
                    .equals(updatedProblem.getProblemId())) {

                problemList.set(i, updatedProblem);
                saveProblems();
                return;
            }
        }
    }

    // Update only the status of a problem.
    public static void updateProblemStatus(String problemId, String status) {

        loadProblems();

        for (FacilityProblem p : problemList) {

            if (p.getProblemId().equals(problemId)) {

                p.setStatus(status);
                saveProblems();
                return;
            }
        }
    }
}