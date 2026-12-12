package academy.attendance;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import academy.data.DataStore;
import academy.instructor.CancelledSessionStore;
import academy.model.AttendanceRecord;
import academy.model.Booking;
import academy.model.ClassInfo;

/**
 * Works out which students should be on the attendance list of a class session.
 *
 * Students pay per session, so only the students who BOOKED (and did not cancel) that class on that
 * date are listed. Sessions from before the booking system started (the older sample history)
 * have no bookings, so for those the enrolled students are used instead.
 */
public final class AttendanceSessions {

    /** How far back the Overview looks for past sessions that still have no attendance. */
    public static final int PENDING_DAYS = 30;

    private AttendanceSessions() { }

    /** The first session date that has a booking. Sessions before this use the enrolled list. */
    public static LocalDate bookingStart() {
        return DataStore.bookings.stream().map(Booking::getSessionDate).min(LocalDate::compareTo).orElse(null);
    }

    /** True when the session is from before bookings existed. */
    public static boolean usesEnrolment(LocalDate day) {
        LocalDate start = bookingStart();
        return start == null || day.isBefore(start);
    }

    /** Students who booked this session and did not cancel. */
    public static List<String> bookedStudents(String classId, LocalDate day) {
        List<String> ids = new ArrayList<>();
        for (Booking b : DataStore.bookings) {
            if (b.getClassId().equals(classId) && b.getSessionDate().equals(day) && "Booked".equals(b.getStatus())
                    && !ids.contains(b.getStudentId())) ids.add(b.getStudentId());
        }
        return ids;
    }

    /**
     * Students to show on the attendance list: booked students (or enrolled students for old sessions),
     * plus anyone who already has a record for this session so an update never loses a row.
     */
    public static List<String> expectedStudents(ClassInfo c, LocalDate day) {
        Set<String> ids = new LinkedHashSet<>(usesEnrolment(day) ? c.getStudentIds() : bookedStudents(c.getId(), day));
        for (AttendanceRecord a : DataStore.attendance) {
            if (a.getClassId().equals(c.getId()) && a.getDate().equals(day)) ids.add(a.getStudentId());
        }
        ids.removeIf(id -> DataStore.students.stream().noneMatch(s -> s.getId().equals(id)));
        return new ArrayList<>(ids);
    }

    public static boolean isScheduled(ClassInfo c, LocalDate day) {
        return c.getDays().contains(day.getDayOfWeek());
    }

    public static boolean isCancelled(ClassInfo c, LocalDate day) {
        return CancelledSessionStore.isCancelled(c.getId(), day);
    }

    public static boolean isTaken(ClassInfo c, LocalDate day) {
        return DataStore.attendance.stream().anyMatch(a -> a.getClassId().equals(c.getId()) && a.getDate().equals(day));
    }

    /** True once the class has started on that day (so attendance can be taken). */
    public static boolean hasStarted(ClassInfo c, LocalDate day) {
        LocalDateTime start = day.atTime(c.getTime());
        return !start.isAfter(LocalDateTime.now());
    }

    /** "Taken", "Not Taken", "Upcoming", "Cancelled" or "No Bookings" for a session. */
    public static String status(ClassInfo c, LocalDate day) {
        if (isCancelled(c, day)) return "Cancelled";
        if (isTaken(c, day)) return "Taken";
        if (expectedStudents(c, day).isEmpty()) return "No Bookings";
        if (day.equals(LocalDate.now()) && !hasStarted(c, day)) return "Upcoming";
        return "Not Taken";
    }

    /** One class on one date. */
    public static final class Slot {
        public final ClassInfo classInfo;
        public final LocalDate date;
        Slot(ClassInfo classInfo, LocalDate date) { this.classInfo = classInfo; this.date = date; }
    }

    /** Classes that run today, in time order. */
    public static List<Slot> today() {
        List<Slot> list = new ArrayList<>();
        LocalDate day = LocalDate.now();
        for (ClassInfo c : DataStore.classes) if (isScheduled(c, day)) list.add(new Slot(c, day));
        list.sort((a, b) -> a.classInfo.getTime().compareTo(b.classInfo.getTime()));
        return list;
    }

    /** Past sessions (before today, within PENDING_DAYS) that had students but no attendance yet, newest first. */
    public static List<Slot> pending() {
        List<Slot> list = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (LocalDate d = today.minusDays(1); !d.isBefore(today.minusDays(PENDING_DAYS)); d = d.minusDays(1)) {
            List<Slot> day = new ArrayList<>();
            for (ClassInfo c : DataStore.classes) {
                if (isScheduled(c, d) && "Not Taken".equals(status(c, d))) day.add(new Slot(c, d));
            }
            day.sort((a, b) -> a.classInfo.getTime().compareTo(b.classInfo.getTime()));
            list.addAll(day);
        }
        return list;
    }

    /**
     * The session "+ Add Attendance" should open: a class running today that has started and still
     * needs attendance, otherwise the newest pending session, otherwise today's first class,
     * otherwise the first class with today's date.
     */
    public static Slot suggested() {
        LocalDate today = LocalDate.now();
        Optional<Slot> due = today().stream().filter(s -> "Not Taken".equals(status(s.classInfo, s.date))).findFirst();
        if (due.isPresent()) return due.get();
        List<Slot> pending = pending();
        if (!pending.isEmpty()) return pending.get(0);
        List<Slot> todays = today();
        if (!todays.isEmpty()) return todays.get(0);
        return DataStore.classes.isEmpty() ? null : new Slot(DataStore.classes.get(0), today);
    }
}
