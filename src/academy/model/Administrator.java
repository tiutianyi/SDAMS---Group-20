package academy.model;

/** An administrator account managed by the academy. */
public final class Administrator {
    private final String id;
    private final String name;
    private final String username;

    public Administrator(String id, String name, String username) {
        this.id = id;
        this.name = name;
        this.username = username;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getUsername() { return username; }
}
