import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Streaming SHA-256 fingerprints, independent of the encryption container. */
public final class HashService {
    public String sha256(Path file) throws IOException {
        if (!Files.isRegularFile(file)) throw new IOException("Input must be a regular file.");
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable.", e);
        }
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    public boolean verify(Path file, String expected) throws IOException {
        if (expected == null || !expected.matches("[0-9a-fA-F]{64}")) {
            throw new IllegalArgumentException("Expected a 64-character hexadecimal SHA-256 digest.");
        }
        return sha256(file).equalsIgnoreCase(expected);
    }

    public boolean compare(Path first, Path second) throws IOException {
        return sha256(first).equals(sha256(second));
    }
}
