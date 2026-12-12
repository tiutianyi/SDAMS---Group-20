package academy.login;

/**
 * The six user roles of the system. Each role opens its own window after login
 * and cannot see the other roles' pages (role-based access control).
 */
public enum Role {
    MANAGER("Manager", "Manager@123"),
    ADMINISTRATOR("Administrator", "Admin@123"),
    INSTRUCTOR("Instructor", "Instructor@123"),
    STUDENT("Student", "Student@123"),
    ATTENDANCE_OFFICER("Attendance Officer", "Officer@123"),
    FACILITIES_OFFICER("Facilities Officer", "Facility@123");

    private final String displayName;
    private final String initialPassword;

    Role(String displayName, String initialPassword) {
        this.displayName = displayName;
        this.initialPassword = initialPassword;
    }

    public String getDisplayName() { return displayName; }

    /** Password every new account of this role starts with, until the user changes it. */
    String getInitialPassword() { return initialPassword; }

    @Override public String toString() { return displayName; }
}
