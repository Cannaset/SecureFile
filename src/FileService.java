import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;

/** Owns the version 1 container format and all file operations. */
public final class FileService {
    public static final int MAX_BYTES = 50 * 1024 * 1024;
    public static final int HEADER_BYTES = 42;
    public static final String SUFFIX = ".sfile";
    private static final byte[] MAGIC = "SFILE001".getBytes(StandardCharsets.US_ASCII);
    private final CryptoService crypto = new CryptoService();

    public record Result(Path output, long inputBytes, long outputBytes, double elapsedMs) {}

    public Path encryptionOutput(Path source) {
        return source.resolveSibling(source.getFileName() + SUFFIX);
    }

    public Path decryptionOutput(Path source) {
        String name = source.getFileName().toString();
        if (!name.endsWith(SUFFIX) || name.length() == SUFFIX.length()) {
            throw new IllegalArgumentException("Choose a valid .sfile filename.");
        }
        return source.resolveSibling(name.substring(0, name.length() - SUFFIX.length()));
    }

    public Result encrypt(Path source, char[] password) throws IOException, GeneralSecurityException {
        return encrypt(source, encryptionOutput(source), password);
    }

    public Result decrypt(Path source, char[] password) throws IOException, GeneralSecurityException {
        return decrypt(source, decryptionOutput(source), password);
    }

    public Result encrypt(Path source, Path output, char[] password)
            throws IOException, GeneralSecurityException {
        long start = System.nanoTime();
        validate(source, output);
        byte[] plain = readBounded(source, MAX_BYTES);
        try {
            byte[] salt = crypto.randomBytes(CryptoService.SALT_BYTES);
            byte[] nonce = crypto.randomBytes(CryptoService.NONCE_BYTES);
            byte[] header = ByteBuffer.allocate(HEADER_BYTES)
                    .put(MAGIC).put((byte) 1).put((byte) 1)
                    .putInt(CryptoService.ITERATIONS).put(salt).put(nonce).array();
            byte[] encrypted = crypto.encrypt(plain, password, salt, nonce, header);
            publish(output, header, encrypted);
            return new Result(output, plain.length, header.length + encrypted.length,
                    (System.nanoTime() - start) / 1_000_000.0);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    public Result decrypt(Path source, Path output, char[] password)
            throws IOException, GeneralSecurityException {
        long start = System.nanoTime();
        validate(source, output);
        byte[] container = readBounded(source, MAX_BYTES + HEADER_BYTES + CryptoService.TAG_BYTES);
        if (container.length < HEADER_BYTES + CryptoService.TAG_BYTES) {
            throw new IOException("Invalid or truncated SecureFile container.");
        }
        byte[] header = Arrays.copyOf(container, HEADER_BYTES);
        ByteBuffer buffer = ByteBuffer.wrap(header);
        byte[] magic = new byte[MAGIC.length];
        buffer.get(magic);
        if (!Arrays.equals(magic, MAGIC) || buffer.get() != 1 || buffer.get() != 1
                || buffer.getInt() != CryptoService.ITERATIONS) {
            throw new IOException("Invalid or unsupported SecureFile header.");
        }
        byte[] salt = new byte[CryptoService.SALT_BYTES];
        byte[] nonce = new byte[CryptoService.NONCE_BYTES];
        buffer.get(salt).get(nonce);
        byte[] encrypted = Arrays.copyOfRange(container, HEADER_BYTES, container.length);
        byte[] plain;
        try {
            plain = crypto.decrypt(encrypted, password, salt, nonce, header);
        } catch (AEADBadTagException e) {
            throw new GeneralSecurityException("Authentication failed: incorrect password or modified file.");
        }
        try {
            publish(output, plain);
            return new Result(output, container.length, plain.length,
                    (System.nanoTime() - start) / 1_000_000.0);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    private void validate(Path source, Path output) throws IOException {
        if (!Files.isRegularFile(source) || !Files.isReadable(source)) {
            throw new IOException("Input must be a readable regular file.");
        }
        if (source.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())
                || Files.exists(output, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Destination already exists. No file was overwritten.");
        }
        if (!Files.isDirectory(output.toAbsolutePath().getParent())) {
            throw new IOException("Output directory does not exist.");
        }
    }

    private byte[] readBounded(Path source, int limit) throws IOException {
        if (Files.size(source) > limit) throw new IOException("File exceeds the 50 MiB plaintext limit.");
        try (InputStream in = Files.newInputStream(source)) {
            byte[] bytes = in.readNBytes(limit + 1);
            if (bytes.length > limit) throw new IOException("File exceeds the supported size limit.");
            return bytes;
        }
    }

    // Stage complete data first; never replace an existing destination.
    private void publish(Path output, byte[]... parts) throws IOException {
        Path destination = output.toAbsolutePath();
        Path temp = Files.createTempFile(destination.getParent(), ".securefile-", ".tmp");
        try {
            try (var stream = Files.newOutputStream(temp, StandardOpenOption.TRUNCATE_EXISTING)) {
                for (byte[] part : parts) stream.write(part);
            }
            Files.move(temp, destination);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
