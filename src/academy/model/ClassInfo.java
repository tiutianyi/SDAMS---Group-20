package academy.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A weekly class, e.g. "Karate Beginner" every Mon & Wed at 6 PM. */
public class ClassInfo {
    private String id;
    private String name;
    private String discipline;
    private String instructorId;
    private List<DayOfWeek> days;
    private LocalTime time;
    private int durationMinutes;
    private int capacity;
    private double sessionFee;     // price of ONE class session (RM)
    private String venue;
    private List<String> studentIds;   // enrolled students (used for attendance)

    public ClassInfo(String id, String name, String discipline, String instructorId, List<DayOfWeek> days,
                     LocalTime time, int durationMinutes, int capacity, double sessionFee, String venue,
                     List<String> studentIds) {
        this.id = id;
        this.name = name;
        this.discipline = discipline;
        this.instructorId = instructorId;
        this.days = days;
        this.time = time;
        this.durationMinutes = durationMinutes;
        this.capacity = capacity;
        this.sessionFee = sessionFee;
        this.venue = venue;
        this.studentIds = new ArrayList<>(studentIds);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDiscipline() { return discipline; }
    public String getInstructorId() { return instructorId; }
    public List<DayOfWeek> getDays() { return days; }
    public LocalTime getTime() { return time; }
    public int getDurationMinutes() { return durationMinutes; }
    public int getCapacity() { return capacity; }
    public double getSessionFee() { return sessionFee; }
    public String getVenue() { return venue; }
    public List<String> getStudentIds() { return studentIds; }

    public boolean isEnrolled(String studentId) { return studentIds.contains(studentId); }

    public void enrol(String studentId) {
        if (!studentIds.contains(studentId)) studentIds.add(studentId);
    }

    public void unenrol(String studentId) { studentIds.remove(studentId); }

    /** e.g. "Mon & Wed, 6:00 PM" */
    public String getSchedule() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < days.size(); i++) {
            if (i > 0) sb.append(" & ");
            sb.append(days.get(i).getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }
        return sb + ", " + academy.data.Format.time(time);
    }

    @Override public String toString() { return name; }
}
