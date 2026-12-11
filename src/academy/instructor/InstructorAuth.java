
package academy.instructor;

import java.security.MessageDigest;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import academy.data.DataStore;
import academy.model.Instructor;

/**
 * Handles Instructor login authentication.
 * All sample instructors share the same initial password.
 */
public final class InstructorAuth {

    private InstructorAuth() { }

    private static final int ITERATIONS = 120000;

    private static final byte[] SALT = {
        (byte) 0x8f, 0x3c, 0x2a, (byte) 0x91,
        (byte) 0xd7, (byte) 0xb4, 0x60, 0x5e,
        0x1a, (byte) 0x9c, 0x72, (byte) 0xf0,
        0x4d, 0x6e, (byte) 0x83, (byte) 0xb1
    };

    // PBKDF2-HMAC-SHA256 hash of the initial password.
    private static final byte[] PASSWORD_HASH = hexToBytes(
        "beebd141b23676bb9c78df1e77ea7b06"
      + "acfa9ebe0852c3e78890cb3ec7ee549e"
    );

    /**
     * Returns the Instructor if login is successful.
     * Returns null if ID or password is incorrect.
     */
    public static Instructor authenticate(
            String instructorId, char[] password) {

        if (instructorId == null || password == null) {
            return null;
        }

        String id = instructorId.trim();

        Instructor instructor = DataStore.instructors.stream()
            .filter(i -> i.getId().equalsIgnoreCase(id))
            .findFirst()
            .orElse(null);

        if (instructor == null) {
            return null;
        }

        byte[] enteredHash = hashPassword(password);

        if (enteredHash == null) {
            return null;
        }

        boolean valid = MessageDigest.isEqual(
            PASSWORD_HASH, enteredHash
        );

        return valid ? instructor : null;
    }

    private static byte[] hashPassword(char[] password) {

        PBEKeySpec spec = new PBEKeySpec(
            password, SALT, ITERATIONS, 256
        );

        try {
            SecretKeyFactory factory =
                SecretKeyFactory.getInstance(
                    "PBKDF2WithHmacSHA256"
                );

            return factory.generateSecret(spec).getEncoded();

        } catch (Exception e) {
            throw new IllegalStateException(
                "Password verification failed.", e
            );

        } finally {
            spec.clearPassword();
        }
    }

    private static byte[] hexToBytes(String hex) {
        byte[] result = new byte[hex.length() / 2];

        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(
                hex.substring(i * 2, i * 2 + 2), 16
            );
        }

        return result;
    }
}
