package careflow.security;

//responsible for password hashing

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.util.Base64;

public class PasswordHasher {

    private static final int SALT_LENGTH = 16;
    private static final int ITERATIONS = 600_000;
    private static final int KEY_LENGTH = 256;

    private final SecureRandom secureRandom = new SecureRandom();

    public record PasswordData(String salt, String hash) {}

    public PasswordData hashPassword(char[] password) {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be empty");
        }

        byte[] salt = new byte[SALT_LENGTH];
        secureRandom.nextBytes(salt);

        byte[] hash = generateHash(password, salt);

        return new PasswordData(
                Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(hash)
        );
    }

    public boolean verifyPassword(
            char[] password,
            String storedSalt,
            String storedHash) {

        if (password == null || storedSalt == null || storedHash == null) {
            return false;
        }

        try {
            byte[] salt = Base64.getDecoder().decode(storedSalt);
            byte[] expectedHash = Base64.getDecoder().decode(storedHash);
            byte[] calculatedHash = generateHash(password, salt);

            return MessageDigest.isEqual(expectedHash, calculatedHash);

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private byte[] generateHash(char[] password, byte[] salt) {

        PBEKeySpec spec = new PBEKeySpec(password,salt,ITERATIONS,KEY_LENGTH);
        try {
            SecretKeyFactory factory =SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception exception) {
            throw new IllegalStateException("Password hashing failed",exception);

        } 
        finally {
            spec.clearPassword();
        }
    }
}