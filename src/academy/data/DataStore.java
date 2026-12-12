package academy.data;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

import academy.model.*;

/**
 * Loads and saves all data as text files in the "data" folder.
 * Each line is one record, fields separated by "|".
 *
 * If a file does not exist yet, sample data is created automatically.
 * Delete the data folder to reset everything back to the sample data.
 */
public final class DataStore {

    private DataStore() { }

    public static final Path DATA_DIR = Paths.get("data");

    public static final List<Student> students = new ArrayList<>();
    public static final List<Instructor> instructors = new ArrayList<>();
    public static final List<StaffMember> staff = new ArrayList<>();
    public static final List<ClassInfo> classes = new ArrayList<>();
    public static final List<AttendanceRecord> attendance = new ArrayList<>();
    public static final List<Booking> bookings = new ArrayList<>();
    public static final List<Payment> payments = new ArrayList<>();
    public static final List<Rating> ratings = new ArrayList<>();
    public static final List<Administrator> administrators = new ArrayList<>();
    public static final List<RevenueRecord> monthlyRevenue = new ArrayList<>();
    public static final List<Equipment> equipment = new ArrayList<>();
    public static final List<FacilityProblem> facilityProblems = new ArrayList<>();

    /* ===================================================== */
    /*  Load / save                                          */
    /* ===================================================== */

    public static void load() {
        clearAll();
        for (String[] f : read("equipment.txt")) {
            if (f.length == 6) {
                try {
                    equipment.add(new Equipment(
                        f[0], f[1], f[2],
                        Integer.parseInt(f[3]),
                        f[4], f[5]
                    ));
                } catch (NumberFormatException e) {
                    System.err.println("Invalid equipment quantity: " + f[0]);
                }
            }
        }
        
        for (String[] f : read("facility_problems.txt")) {
            if (f.length >= 6) {
                FacilityProblem problem = new FacilityProblem(
                    f[0], f[1], f[2],
                    f[3], f[4], f[5]
                );

                // Read archive information if available
                if (f.length >= 8) {
                    problem.setDeleted(Boolean.parseBoolean(f[6]));
                    problem.setDeletedDate(f[7].isEmpty() ? null : f[7]);
                }

                facilityProblems.add(problem);
            }
        }

        if (!Files.exists(DATA_DIR.resolve("facility_problems.txt"))) {
            Seed.createFacilityProblems();      // sample reports so the Facilities Officer pages are not empty
            saveFacilityProblems();
        }

        if (!Files.exists(DATA_DIR.resolve("students.txt"))) {
            Seed.create();
            Seed.createAdministrators();
            Seed.createRevenue();
            saveAll();
            return;
        }
        for (String[] f : read("students.txt")) students.add(new Student(f[0], f[1], f[2], f[3]));
        for (String[] f : read("instructors.txt")) {
            instructors.add(new Instructor(f[0], f[1], f[2],
                    f.length > 3 ? f[3] : "", f.length > 4 ? f[4] : ""));
        }
        for (String[] f : read("staff.txt")) {
            if (f.length >= 6) staff.add(new StaffMember(f[0], f[1], f[2], f[3], f[4], f[5]));
        }
        for (String[] f : read("classes.txt")) {
            List<DayOfWeek> days = new ArrayList<>();
            for (String d : f[4].split(",")) if (!d.isEmpty()) days.add(DayOfWeek.valueOf(d));
            List<String> enrolled = f[10].isEmpty() ? new ArrayList<>() : Arrays.asList(f[10].split(","));
            classes.add(new ClassInfo(f[0], f[1], f[2], f[3], days, LocalTime.parse(f[5]),
                    Integer.parseInt(f[6]), Integer.parseInt(f[7]), Double.parseDouble(f[8]), f[9], enrolled));
        }
        for (String[] f : read("attendance.txt"))
            attendance.add(new AttendanceRecord(f[0], f[1], f[2], LocalDate.parse(f[3]), f[4], f[5]));
        for (String[] f : read("bookings.txt"))
            bookings.add(new Booking(f[0], f[1], f[2], LocalDate.parse(f[3]), f[4], LocalDate.parse(f[5])));
        for (String[] f : read("payments.txt")) {
            Payment pay = new Payment(f[0], f[1], f[2], YearMonth.parse(f[3]), Double.parseDouble(f[4]),
                    f[5], LocalDate.parse(f[6]), f[7], f.length > 8 ? f[8] : "", f.length > 9 ? f[9] : Payment.PAID);
            if (f.length > 10) pay.setReceiptFile(f[10]);
            payments.add(pay);
        }
        for (String[] f : read("ratings.txt"))
            ratings.add(new Rating(f[0], f[1], f[2], f[3], Integer.parseInt(f[4]), f[5], LocalDate.parse(f[6])));
        loadManagerData();
    }

    private static void clearAll() {
        students.clear(); instructors.clear(); staff.clear(); classes.clear(); attendance.clear(); equipment.clear(); facilityProblems.clear();
        bookings.clear(); payments.clear(); ratings.clear(); administrators.clear(); monthlyRevenue.clear();
    }

    public static void saveAll() {
        saveStudents(); saveInstructors(); saveStaff(); saveClasses(); saveAttendance();
        saveBookings(); savePayments(); saveRatings(); saveAdministrators(); saveMonthlyRevenue(); saveEquipment(); saveFacilityProblems();
    }

    public static void saveStudents() {
        write("students.txt", students.stream()
                .map(s -> line(s.getId(), s.getName(), s.getPhone(), s.getEmail())).collect(Collectors.toList()));
    }

    public static void saveInstructors() {
        write("instructors.txt", instructors.stream()
                .map(i -> line(i.getId(), i.getName(), i.getSpeciality(), i.getPhone(), i.getEmail()))
                .collect(Collectors.toList()));
    }

    public static void saveStaff() {
        write("staff.txt", staff.stream()
                .map(s -> line(s.getId(), s.getRoleCode(), s.getName(), s.getEmail(), s.getPhone(), s.getDetail()))
                .collect(Collectors.toList()));
    }

    public static void saveClasses() {
        write("classes.txt", classes.stream().map(c -> line(c.getId(), c.getName(), c.getDiscipline(),
                c.getInstructorId(),
                c.getDays().stream().map(DayOfWeek::name).collect(Collectors.joining(",")),
                c.getTime().toString(), String.valueOf(c.getDurationMinutes()), String.valueOf(c.getCapacity()),
                String.valueOf(c.getSessionFee()), c.getVenue(), String.join(",", c.getStudentIds())))
                .collect(Collectors.toList()));
    }

    public static void saveAttendance() {
        write("attendance.txt", attendance.stream().map(a -> line(a.getId(), a.getClassId(), a.getStudentId(),
                a.getDate().toString(), a.getStatus(), a.getRemarks())).collect(Collectors.toList()));
    }

    public static void saveBookings() {
        write("bookings.txt", bookings.stream().map(b -> line(b.getId(), b.getStudentId(), b.getClassId(),
                b.getSessionDate().toString(), b.getStatus(), b.getBookedOn().toString())).collect(Collectors.toList()));
    }

    public static void savePayments() {
        write("payments.txt", payments.stream().map(p -> line(p.getId(), p.getStudentId(), p.getClassId(),
                p.getMonth().toString(), String.valueOf(p.getAmount()), p.getMethod(), p.getDate().toString(),
                p.getReference(), p.getBookingId(), p.getStatus(), p.getReceiptFile())).collect(Collectors.toList()));
    }

    public static void saveRatings() {
        write("ratings.txt", ratings.stream().map(r -> line(r.getId(), r.getStudentId(), r.getInstructorId(),
                r.getClassId(), String.valueOf(r.getStars()), r.getComment(), r.getDate().toString()))
                .collect(Collectors.toList()));
    }

    private static void loadManagerData() {
        if (Files.exists(DATA_DIR.resolve("administrators.txt"))) {
            for (String[] f : read("administrators.txt")) {
                administrators.add(new Administrator(f[0], f[1], f[2]));
            }
        } else {
            Seed.createAdministrators();
        }

        if (Files.exists(DATA_DIR.resolve("revenue.txt"))) {
            for (String[] f : read("revenue.txt")) {
                monthlyRevenue.add(new RevenueRecord(YearMonth.parse(f[0]), Integer.parseInt(f[1]),
                        Double.parseDouble(f[2])));
            }
        } else {
            Seed.createRevenue();
        }
    }

    public static void saveAdministrators() {
        write("administrators.txt", administrators.stream()
                .map(a -> line(a.getId(), a.getName(), a.getUsername()))
                .collect(Collectors.toList()));
    }

    public static void saveMonthlyRevenue() {
        write("revenue.txt", monthlyRevenue.stream()
                .map(r -> line(r.getMonth().toString(), String.valueOf(r.getRegistrations()),
                        String.valueOf(r.getRevenue())))
                .collect(Collectors.toList()));
    }

    public static void saveEquipment() {
        write("equipment.txt", equipment.stream()
                .map(e -> line(
                    e.getEquipmentId(),
                    e.getEquipmentName(),
                    e.getCategory(),
                    String.valueOf(e.getQuantity()),
                    e.getCondition(),
                    e.getLocation()
                ))
                .collect(Collectors.toList()));
    }

    
    public static void saveFacilityProblems() {
        write("facility_problems.txt", facilityProblems.stream()
                .map(p -> line(
                    p.getProblemId(),
                    p.getDescription(),
                    p.getLocation(),
                    p.getReportedBy(),
                    p.getDateReported(),
                    p.getStatus(),
                    String.valueOf(p.isDeleted()),
                    p.getDeletedDate() == null ? "" : p.getDeletedDate()
                ))
                .collect(Collectors.toList()));
    }

    public static String nextAdministratorId() {
        return nextId(administrators.stream().map(Administrator::getId).collect(Collectors.toList()), "ADM", 3);
    }

    public static void addAdministrator(Administrator administrator) {
        administrators.add(administrator);
        saveAdministrators();
    }

    public static void updateAdministrator(Administrator updated) {
        for (int i = 0; i < administrators.size(); i++) {
            if (administrators.get(i).getId().equals(updated.getId())) {
                administrators.set(i, updated);
                saveAdministrators();
                return;
            }
        }
        throw new IllegalArgumentException("Administrator not found: " + updated.getId());
    }

    public static void deleteAdministrator(String id) {
        boolean removed = administrators.removeIf(administrator -> administrator.getId().equals(id));
        if (!removed) throw new IllegalArgumentException("Administrator not found: " + id);
        saveAdministrators();
    }

    /* ---------- file helpers ---------- */

    private static String clean(String s) {
        return s == null ? "" : s.replace("|", "/").replace("\n", " ").replace("\r", " ");
    }

    private static String line(String... fields) {
        return Arrays.stream(fields).map(DataStore::clean).collect(Collectors.joining("|"));
    }

    private static List<String[]> read(String file) {
        List<String[]> rows = new ArrayList<>();
        Path p = DATA_DIR.resolve(file);
        if (!Files.exists(p)) return rows;
        try {
            for (String l : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                if (!l.trim().isEmpty()) rows.add(l.split("\\|", -1));
            }
        } catch (IOException e) {
            System.err.println("Could not read " + p + ": " + e.getMessage());
        }
        return rows;
    }

    private static void write(String file, List<String> lines) {
        try {
            Files.createDirectories(DATA_DIR);
            Files.write(DATA_DIR.resolve(file), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not save " + file + ": " + e.getMessage());
        }
    }

    /* ===================================================== */
    /*  Equipment Management                                 */
    /* ===================================================== */

    public static String nextEquipmentId() {
        return nextId(
            equipment.stream()
                    .map(Equipment::getEquipmentId)
                    .collect(Collectors.toList()),
        "EQ", 3
            );
    }

    public static void addEquipment(Equipment newEquipment) {
        equipment.add(newEquipment);
        saveEquipment();
    }

    public static void updateEquipment(Equipment updatedEquipment) {
        for (int i = 0; i < equipment.size(); i++) {
            if (equipment.get(i).getEquipmentId()
                    .equals(updatedEquipment.getEquipmentId())) {

                equipment.set(i, updatedEquipment);
                saveEquipment();
                return;
            }
        }

        throw new IllegalArgumentException(
                "Equipment not found: " + updatedEquipment.getEquipmentId()
        );
    }

    public static void deleteEquipment(String equipmentId) {
        boolean removed = equipment.removeIf(
                e -> e.getEquipmentId().equals(equipmentId)
        );

        if (!removed) {
            throw new IllegalArgumentException(
                    "Equipment not found: " + equipmentId
            );
        }

        saveEquipment();
    }

    /* ===================================================== */
    /*  Facility Problem Management                          */
    /* ===================================================== */

    public static void addFacilityProblem(FacilityProblem problem) {
        facilityProblems.add(problem);
        saveFacilityProblems();
    }

    public static void updateFacilityProblem(FacilityProblem updatedProblem) {
        for (int i = 0; i < facilityProblems.size(); i++) {
            if (facilityProblems.get(i).getProblemId()
                    .equals(updatedProblem.getProblemId())) {

                facilityProblems.set(i, updatedProblem);
                saveFacilityProblems();
                return;
            }
        }

        throw new IllegalArgumentException(
                "Facility problem not found: " + updatedProblem.getProblemId()
        );
    }

    public static void updateFacilityProblemStatus(
            String problemId, String newStatus) {

        for (FacilityProblem problem : facilityProblems) {
            if (problem.getProblemId().equals(problemId)) {
                problem.setStatus(newStatus);
                saveFacilityProblems();
                return;
            }
        }

        throw new IllegalArgumentException(
                "Facility problem not found: " + problemId
        );
    }

        
    public static void archiveFacilityProblem(String problemId) {
        for (FacilityProblem problem : facilityProblems) {
            if (problem.getProblemId().equals(problemId)) {

                problem.setDeleted(true);
                problem.setDeletedDate(LocalDate.now().toString());

                saveFacilityProblems();
                return;
            }
        }

        throw new IllegalArgumentException(
                "Facility problem not found: " + problemId
        );
    }

    /* ===================================================== */
    /*  Lookups                                              */
    /* ===================================================== */

    public static Student student(String id) {
        return students.stream().filter(s -> s.getId().equals(id)).findFirst()
                .orElse(new Student(id, "Unknown", "", ""));
    }

    public static Instructor instructor(String id) {
        return instructors.stream().filter(i -> i.getId().equals(id)).findFirst()
                .orElse(new Instructor(id, "Unknown", ""));
    }

    public static ClassInfo classInfo(String id) {
        return classes.stream().filter(c -> c.getId().equals(id)).findFirst().orElse(null);
    }

    public static String className(String id) {
        ClassInfo c = classInfo(id);
        return c == null ? "Unknown" : c.getName();
    }

    public static String instructorOfClass(String classId) {
        ClassInfo c = classInfo(classId);
        return c == null ? "Unknown" : instructor(c.getInstructorId()).getName();
    }

    /** Next ID like S007, A0123, B0010 ... */
    public static String nextId(List<String> existingIds, String prefix, int digits) {
        int max = 0;
        for (String id : existingIds) {
            try { max = Math.max(max, Integer.parseInt(id.substring(prefix.length()))); }
            catch (NumberFormatException | StringIndexOutOfBoundsException ignored) { }
        }
        return prefix + String.format("%0" + digits + "d", max + 1);
    }

    public static String nextStudentId() {
        // payment records of deleted students are kept, so their IDs are never given to a new student
        List<String> used = students.stream().map(Student::getId).collect(Collectors.toList());
        payments.forEach(p -> used.add(p.getStudentId()));
        return nextId(used, "S", 3);
    }

    public static String nextAttendanceId() {
        return nextId(attendance.stream().map(AttendanceRecord::getId).collect(Collectors.toList()), "A", 4);
    }

    public static String nextBookingId() {
        return nextId(bookings.stream().map(Booking::getId).collect(Collectors.toList()), "B", 4);
    }

    public static String nextPaymentId() {
        return nextId(payments.stream().map(Payment::getId).collect(Collectors.toList()), "P", 4);
    }

    public static String nextRatingId() {
        return nextId(ratings.stream().map(Rating::getId).collect(Collectors.toList()), "R", 4);
    }

    /* ===================================================== */
    /*  Class sessions                                       */
    /* ===================================================== */

    public static int bookedCount(String classId, LocalDate date) {
        return (int) bookings.stream().filter(b -> b.getClassId().equals(classId)
                && b.getSessionDate().equals(date) && "Booked".equals(b.getStatus())).count();
    }

    public static Session session(ClassInfo c, LocalDate date) {
        return new Session(c, date, bookedCount(c.getId(), date));
    }

    /** Every session of every class between two dates (inclusive), sorted by date and time. */
    public static List<Session> sessionsBetween(LocalDate from, LocalDate to) {
        List<Session> list = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            for (ClassInfo c : classes) {
                if (c.getDays().contains(d.getDayOfWeek())) list.add(session(c, d));
            }
        }
        list.sort(Comparator.comparing(Session::getDate).thenComparing(s -> s.getClassInfo().getTime()));
        return list;
    }

    /** Receipt reference like SDA-2612-0004 */
    public static String paymentReference(YearMonth m, String paymentId) {
        return String.format("SDA-%02d%02d-%s", m.getYear() % 100, m.getMonthValue(), paymentId.substring(1));
    }

    public static final class RevenueRecord {
        private final YearMonth month;
        private final int registrations;
        private final double revenue;

        public RevenueRecord(YearMonth month, int registrations, double revenue) {
            this.month = month;
            this.registrations = registrations;
            this.revenue = revenue;
        }

        public YearMonth getMonth() { return month; }
        public int getRegistrations() { return registrations; }
        public double getRevenue() { return revenue; }
    }

    /** All disciplines, sorted, without duplicates. */
    public static List<String> disciplines() {
        return classes.stream().map(ClassInfo::getDiscipline).distinct().sorted().collect(Collectors.toList());
    }
}
