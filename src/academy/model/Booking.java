package academy.model;

import java.time.LocalDate;

/** A student's booking of one class session (class + date). */
public class Booking {
    private String id;
    private String studentId;
    private String classId;
    private LocalDate sessionDate;
    private String status;          // Booked or Cancelled
    private LocalDate bookedOn;

    public Booking(String id, String studentId, String classId, LocalDate sessionDate, String status, LocalDate bookedOn) {
        this.id = id;
        this.studentId = studentId;
        this.classId = classId;
        this.sessionDate = sessionDate;
        this.status = status;
        this.bookedOn = bookedOn;
    }

    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getClassId() { return classId; }
    public LocalDate getSessionDate() { return sessionDate; }
    public String getStatus() { return status; }
    public LocalDate getBookedOn() { return bookedOn; }
    public void setSessionDate(LocalDate d) { this.sessionDate = d; }
    /** Used when a student changes the booking to another class. */
    public void setClassId(String classId) { this.classId = classId; }
    public void setStatus(String status) { this.status = status; }

    /** What the student sees: a past "Booked" class becomes "Completed". */
    public String getDisplayStatus() {
        if ("Booked".equals(status) && sessionDate.isBefore(LocalDate.now())) return "Completed";
        return status;
    }
}
