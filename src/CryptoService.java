import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Cryptographic operations using Java's standard security providers. */
public final class CryptoService {
    public static final int ITERATIONS = 600_000;
    public static final int SALT_BYTES = 16;
    public static final int NONCE_BYTES = 12;
    public static final int TAG_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    public byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    public byte[] deriveKey(char[] password, byte[] salt) throws GeneralSecurityException {
        if (password == null || password.length == 0 ||
                java.nio.CharBuffer.wrap(password).chars().allMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Password must not be blank.");
        }
        if (salt.length != SALT_BYTES) {
            throw new IllegalArgumentException("Invalid salt length.");
        }
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    public byte[] encrypt(byte[] plain, char[] password, byte[] salt,
                          byte[] nonce, byte[] header) throws GeneralSecurityException {
        return transform(Cipher.ENCRYPT_MODE, plain, password, salt, nonce, header);
    }

    public byte[] decrypt(byte[] encrypted, char[] password, byte[] salt,
                          byte[] nonce, byte[] header) throws GeneralSecurityException {
        return transform(Cipher.DECRYPT_MODE, encrypted, password, salt, nonce, header);
    }

    private byte[] transform(int mode, byte[] input, char[] password, byte[] salt,
                             byte[] nonce, byte[] header) throws GeneralSecurityException {
        if (nonce.length != NONCE_BYTES) throw new IllegalArgumentException("Invalid nonce.");
        byte[] key = deriveKey(password, salt);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD(header);
            return cipher.doFinal(input);
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }
}
