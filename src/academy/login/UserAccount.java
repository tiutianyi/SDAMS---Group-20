package academy.login;

/** The person who is logged in: their role, their ID in the data files and their name. */
public class UserAccount {
    private final String username;
    private final Role role;
    private final String linkedId;
    private final String name;

    public UserAccount(String username, Role role, String linkedId, String name) {
        this.username = username;
        this.role = role;
        this.linkedId = linkedId;
        this.name = name;
    }

    /** Lower-case login name (used as the key for the saved password). */
    public String getUsername() { return username; }
    public Role getRole() { return role; }
    /** ID in the data files, e.g. S001, I002, ADM001, O001. */
    public String getLinkedId() { return linkedId; }
    public String getName() { return name; }
}
