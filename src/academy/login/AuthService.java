package academy.login;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import academy.data.DataStore;
import academy.model.Administrator;
import academy.model.Instructor;
import academy.model.StaffMember;
import academy.model.Student;

/**
 * Login, passwords and role-based access for every user.
 *
 * Who can log in comes from the existing data, so nothing extra has to be created:
 *   Manager            username "manager"
 *   Administrator      their username (e.g. jordan.lee) or ID (ADM001) - added by the Manager
 *   Instructor         instructor ID (e.g. I001)                       - added by the Administrator
 *   Attendance Officer staff ID (e.g. O001)                            - added by the Administrator
 *   Facilities Officer staff ID (e.g. F001)                            - added by the Administrator
 *   Student            student ID (e.g. S001)                          - added by Admin / Attendance Officer
 *
 * Every account starts with its role's initial password. When a user changes it, only a salted
 * PBKDF2 hash is saved in data/accounts.txt (the real password is never stored).
 * If a user is deleted, their account stops working automatically.
 */
public final class AuthService {

    private AuthService() { }

    public static final int MAX_ATTEMPTS = 5;
    public static final int LOCK_SECONDS = 60;
    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Path FILE = DataStore.DATA_DIR.resolve("accounts.txt");
    private static final int ITERATIONS = 65536;

    /** username -> { saltHex, hashHex, changedDate, role, name } */
    private static final Map<String, String[]> saved = new HashMap<>();
    private static final Map<String, Integer> failedAttempts = new HashMap<>();
    private static final Map<String, Instant> lockedUntil = new HashMap<>();
    private static boolean loaded;

    private static UserAccount current;

    /* ======================= result of a login ======================= */

    public static final class LoginResult {
        public final UserAccount user;      // null if login failed
        public final String error;          // message for the user if login failed
        public final boolean usingInitialPassword;

        private LoginResult(UserAccount user, String error, boolean initial) {
            this.user = user; this.error = error; this.usingInitialPassword = initial;
        }
        static LoginResult ok(UserAccount u, boolean initial) { return new LoginResult(u, null, initial); }
        static LoginResult fail(String msg) { return new LoginResult(null, msg, false); }
        public boolean success() { return user != null; }
    }

    /* ======================= find a user ======================= */

    /** Finds the account for a username or ID (not case-sensitive), or null if there is none. */
    public static UserAccount findUser(String login) {
        if (login == null) return null;
        String u = login.trim();
        if (u.isEmpty()) return null;

        if (u.equalsIgnoreCase("manager")) return new UserAccount("manager", Role.MANAGER, "M001", "Academy Manager");

        for (Administrator a : DataStore.administrators) {
            if (a.getUsername().equalsIgnoreCase(u) || a.getId().equalsIgnoreCase(u))
                return new UserAccount(a.getId().toLowerCase(), Role.ADMINISTRATOR, a.getId(), a.getName());
        }
        for (Instructor i : DataStore.instructors) {
            if (i.getId().equalsIgnoreCase(u))
                return new UserAccount(i.getId().toLowerCase(), Role.INSTRUCTOR, i.getId(), i.getName());
        }
        for (StaffMember s : DataStore.staff) {
            if (!s.getId().equalsIgnoreCase(u)) continue;
            if ("O".equals(s.getRoleCode()))
                return new UserAccount(s.getId().toLowerCase(), Role.ATTENDANCE_OFFICER, s.getId(), s.getName());
            if ("F".equals(s.getRoleCode()))
                return new UserAccount(s.getId().toLowerCase(), Role.FACILITIES_OFFICER, s.getId(), s.getName());
        }
        for (Student s : DataStore.students) {
            if (s.getId().equalsIgnoreCase(u))
                return new UserAccount(s.getId().toLowerCase(), Role.STUDENT, s.getId(), s.getName());
        }
        return null;
    }

    /* ======================= login ======================= */

    public static LoginResult login(String username, char[] password) {
        load();
        if (username == null || username.trim().isEmpty()) return LoginResult.fail("Please enter your username.");
        if (password == null || password.length == 0) return LoginResult.fail("Please enter your password.");

        String key = username.trim().toLowerCase(Locale.ROOT);
        Instant until = lockedUntil.get(key);
        if (until != null && Instant.now().isBefore(until)) {
            long secs = Math.max(1, (until.toEpochMilli() - Instant.now().toEpochMilli() + 999) / 1000);
            return LoginResult.fail("Too many wrong attempts. Please try again in " + secs + " seconds.");
        }

        UserAccount user = findUser(username);
        boolean ok = user != null && checkPassword(user, password);
        if (!ok) {
            int n = failedAttempts.merge(key, 1, Integer::sum);
            if (n >= MAX_ATTEMPTS) {
                failedAttempts.remove(key);
                lockedUntil.put(key, Instant.now().plusSeconds(LOCK_SECONDS));
                return LoginResult.fail("Too many wrong attempts. This account is locked for " + LOCK_SECONDS + " seconds.");
            }
            // same message for unknown user and wrong password, so usernames can't be guessed
            return LoginResult.fail("Invalid username or password." + (n >= 3 ? " (" + (MAX_ATTEMPTS - n) + " attempt(s) left)" : ""));
        }

        failedAttempts.remove(key);
        lockedUntil.remove(key);
        current = user;
        return LoginResult.ok(user, !hasOwnPassword(user));
    }

    public static UserAccount currentUser() { return current; }
    public static void logout() { current = null; }

    /* ======================= change password ======================= */

    /** @return an error message, or null if the password was changed */
    public static String changePassword(String username, char[] oldPassword, char[] newPassword, char[] confirm) {
        load();
        UserAccount user = findUser(username);
        if (user == null || oldPassword == null || !checkPassword(user, oldPassword))
            return "Username or current password is incorrect.";
        String problem = passwordProblem(user, newPassword, confirm);
        if (problem != null) return problem;
        if (Arrays.equals(oldPassword, newPassword)) return "The new password must be different from the current one.";

        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        saved.put(user.getUsername(), new String[] { hex(salt), hex(hash(newPassword, salt)), LocalDate.now().toString(),
                user.getRole().name(), user.getName() });
        save();
        return null;
    }

    /* ======================= reset / forget (used by Manager and Administrator) ======================= */

    /**
     * Sets a user's password back to their role's initial password (e.g. when they forgot it).
     * @return the initial password to tell the user, or null if the user does not exist
     */
    public static String resetPassword(String login) {
        load();
        UserAccount user = findUser(login);
        if (user == null) return null;
        saved.remove(user.getUsername());
        failedAttempts.remove(user.getUsername());
        lockedUntil.remove(user.getUsername());
        save();
        return user.getRole().getInitialPassword();
    }

    /** Removes a deleted user's saved password so it never carries over to a new user with the same ID. */
    public static void forget(String id) {
        load();
        if (id != null && saved.remove(id.trim().toLowerCase(Locale.ROOT)) != null) save();
        if (id != null) academy.common.ProfilePictures.delete(id);   // their profile picture is removed too
    }

    /** Call when a user's name is edited, so their own password keeps working. */
    public static void renamed(String id, String newName) {
        load();
        String[] rec = id == null ? null : saved.get(id.trim().toLowerCase(Locale.ROOT));
        if (rec != null && rec.length >= 5) { rec[4] = newName; save(); }
    }

    /** Initial password of a role, to show to the Manager / Administrator after a reset. */
    public static String initialPasswordOf(Role role) { return role.getInitialPassword(); }

    /**
     * Usernames an administrator may not use, because they would clash with another login:
     * "manager" and anything shaped like an ID (S001, I001, O001, F001, ADM001, M001).
     */
    public static boolean isReservedUsername(String username) {
        String u = username == null ? "" : username.trim();
        return u.equalsIgnoreCase("manager") || u.matches("(?i)(S|I|O|F|M|ADM)\\d+");
    }

    /** Password rules: at least 8 characters, with a letter and a number, not the initial password. */
    public static String passwordProblem(UserAccount user, char[] pw, char[] confirm) {
        if (pw == null || pw.length < MIN_PASSWORD_LENGTH) return "The new password must be at least " + MIN_PASSWORD_LENGTH + " characters.";
        boolean letter = false, digit = false;
        for (char c : pw) { if (Character.isLetter(c)) letter = true; if (Character.isDigit(c)) digit = true; if (c == '|') return "The password cannot contain the | character."; }
        if (!letter || !digit) return "The new password must contain at least one letter and one number.";
        if (new String(pw).equals(user.getRole().getInitialPassword())) return "Please choose a password different from the initial password.";
        if (!Arrays.equals(pw, confirm)) return "The new password and confirmation do not match.";
        return null;
    }

    /* ======================= internals ======================= */

    /** True if the user has never changed their initial password. */
    public static boolean isUsingInitialPassword(UserAccount user) {
        load();
        return !hasOwnPassword(user);
    }

    private static boolean hasOwnPassword(UserAccount user) {
        String[] rec = saved.get(user.getUsername());
        if (rec == null) return false;
        return rec.length < 5 || rec[3].isEmpty() || (rec[3].equals(user.getRole().name()) && rec[4].equalsIgnoreCase(user.getName()));
    }

    private static boolean checkPassword(UserAccount user, char[] password) {
        String[] rec = saved.get(user.getUsername());
        // a saved password only counts if it belongs to the same person (same role and name)
        if (rec != null && rec.length >= 5 && !rec[3].isEmpty()
                && (!rec[3].equals(user.getRole().name()) || !rec[4].equalsIgnoreCase(user.getName()))) rec = null;
        if (rec == null) {
            // still using the role's initial password
            return MessageDigest.isEqual(new String(password).getBytes(StandardCharsets.UTF_8),
                    user.getRole().getInitialPassword().getBytes(StandardCharsets.UTF_8));
        }
        byte[] salt = unhex(rec[0]);
        return MessageDigest.isEqual(unhex(rec[1]), hash(password, salt));
    }

    private static byte[] hash(char[] password, byte[] salt) {
        try {
            KeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is not available", e);
        }
    }

    /** Reads data/accounts.txt (username|salt|hash|date). */
    public static void load() {
        if (loaded) return;
        loaded = true;
        saved.clear();
        if (!Files.exists(FILE)) return;
        try {
            for (String line : Files.readAllLines(FILE, StandardCharsets.UTF_8)) {
                String[] f = line.split("\\|", -1);
                if (f.length >= 3 && !f[0].isEmpty())
                    saved.put(f[0], new String[] { f[1], f[2], f.length > 3 ? f[3] : "", f.length > 4 ? f[4] : "", f.length > 5 ? f[5] : "" });
            }
        } catch (IOException e) {
            System.err.println("Could not read accounts: " + e.getMessage());
        }
    }

    /** Forget cached passwords so they are read from the file again (e.g. after data reset). */
    public static void reload() { loaded = false; load(); }

    private static void save() {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, String[]> e : saved.entrySet())
            lines.add(e.getKey() + "|" + String.join("|", e.getValue()).replace("\n", " "));
        Collections.sort(lines);
        try {
            Files.createDirectories(FILE.getParent());
            Files.write(FILE, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not save accounts: " + e.getMessage());
        }
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return out;
    }
}
