package hms.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Uses the JDK's password hashing support, without an extra library. */
public final class Passwords {
    private Passwords() { }

    public static boolean matches(char[] password, String salt, String expected) {
        PBEKeySpec spec = new PBEKeySpec(password, Base64.getDecoder().decode(salt), 120000, 256);
        try {
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(actual, Base64.getDecoder().decode(expected));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Password verification is unavailable.", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
