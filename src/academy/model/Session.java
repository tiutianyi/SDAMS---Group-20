package academy.model;

import java.time.LocalDate;

/** One class on one date. Sessions are worked out from each class's weekly days, not stored. */
public class Session {
    private final ClassInfo classInfo;
    private final LocalDate date;
    private final int bookedCount;

    public Session(ClassInfo classInfo, LocalDate date, int bookedCount) {
        this.classInfo = classInfo;
        this.date = date;
        this.bookedCount = bookedCount;
    }

    public ClassInfo getClassInfo() { return classInfo; }
    public LocalDate getDate() { return date; }
    public int getBookedCount() { return bookedCount; }
    public int getSeatsLeft() { return classInfo.getCapacity() - bookedCount; }
}
