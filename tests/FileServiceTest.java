import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.IOException;
import java.security.GeneralSecurityException;
import static org.junit.jupiter.api.Assertions.*;

class FileServiceTest {
    @TempDir Path temp;
    private final FileService files = new FileService();
    private final char[] password = "fixture-password".toCharArray();

    private Path fixture() throws IOException {
        return Files.writeString(temp.resolve("sample.txt"), "SecureFile synthetic test fixture.");
    }

    @Test void roundTrip() throws Exception {
        Path original = fixture();
        Path encrypted = files.encrypt(original, password).output();
        Path restored = temp.resolve("restored.txt");
        files.decrypt(encrypted, restored, password);
        assertEquals(-1, Files.mismatch(original, restored));
        assertEquals(Files.size(original) + 58, Files.size(encrypted));
    }

    @Test void wrongPasswordDoesNotPublishPlaintext() throws Exception {
        Path encrypted = files.encrypt(fixture(), password).output();
        Path restored = temp.resolve("restored.txt");
        assertThrows(GeneralSecurityException.class,
                () -> files.decrypt(encrypted, restored, "wrong".toCharArray()));
        assertFalse(Files.exists(restored));
    }

    @Test void ciphertextTamperingRejected() throws Exception {
        Path encrypted = files.encrypt(fixture(), password).output();
        byte[] bytes = Files.readAllBytes(encrypted);
        bytes[FileService.HEADER_BYTES] ^= 1;
        Files.write(encrypted, bytes);
        Path restored = temp.resolve("restored.txt");
        assertThrows(GeneralSecurityException.class, () -> files.decrypt(encrypted, restored, password));
        assertFalse(Files.exists(restored));
    }

    @Test void tagTamperingRejected() throws Exception {
        Path encrypted = files.encrypt(fixture(), password).output();
        byte[] bytes = Files.readAllBytes(encrypted);
        bytes[bytes.length - 1] ^= 1;
        Files.write(encrypted, bytes);
        Path restored = temp.resolve("restored.txt");
        assertThrows(GeneralSecurityException.class, () -> files.decrypt(encrypted, restored, password));
        assertFalse(Files.exists(restored));
    }

    @Test void nonceTamperingRejected() throws Exception {
        Path encrypted = files.encrypt(fixture(), password).output();
        byte[] bytes = Files.readAllBytes(encrypted);
        bytes[30] ^= 1;
        Files.write(encrypted, bytes);
        Path restored = temp.resolve("restored.txt");
        assertThrows(GeneralSecurityException.class, () -> files.decrypt(encrypted, restored, password));
        assertFalse(Files.exists(restored));
    }

    @Test void invalidIterationCountRejected() throws Exception {
        Path encrypted = files.encrypt(fixture(), password).output();
        byte[] bytes = Files.readAllBytes(encrypted);
        bytes[13] ^= 1;
        Files.write(encrypted, bytes);
        assertThrows(IOException.class, () -> files.decrypt(encrypted, temp.resolve("restored"), password));
    }

    @Test void truncatedFileRejected() throws Exception {
        Path encrypted = files.encrypt(fixture(), password).output();
        Files.write(encrypted, new byte[10]);
        Path restored = temp.resolve("restored");
        assertThrows(IOException.class, () -> files.decrypt(encrypted, restored, password));
        assertFalse(Files.exists(restored));
    }

    @Test void emptyFileRoundTrip() throws Exception {
        Path original = Files.createFile(temp.resolve("empty"));
        Path encrypted = files.encrypt(original, password).output();
        Path restored = temp.resolve("restored");
        files.decrypt(encrypted, restored, password);
        assertEquals(0, Files.size(restored));
        assertEquals(58, Files.size(encrypted));
    }

    @Test void invalidPathRejected() {
        assertThrows(IOException.class, () -> files.encrypt(temp.resolve("missing"), password));
    }

    @Test void overwriteProtection() throws Exception {
        Path original = fixture();
        Path output = Files.writeString(temp.resolve("existing"), "retain");
        assertThrows(IOException.class, () -> files.encrypt(original, output, password));
        assertThrows(IOException.class, () -> files.encrypt(original, original, password));
        assertEquals("retain", Files.readString(output));
        Path encrypted = files.encrypt(original, password).output();
        assertThrows(IOException.class, () -> files.decrypt(encrypted, password));
        assertEquals("SecureFile synthetic test fixture.", Files.readString(original));
    }

    @Test void blankPasswordRejected() throws Exception {
        Path original = fixture();
        assertThrows(IllegalArgumentException.class, () -> files.encrypt(original, new char[0]));
        assertFalse(Files.exists(files.encryptionOutput(original)));
    }

    @Test void repeatedEncryptionUsesFreshSaltAndNonce() throws Exception {
        Path original = fixture();
        Path a = files.encrypt(original, password).output();
        Path b = temp.resolve("other.sfile");
        files.encrypt(original, b, password);
        byte[] first = Files.readAllBytes(a), second = Files.readAllBytes(b);
        assertFalse(java.util.Arrays.equals(java.util.Arrays.copyOfRange(first, 14, 30),
                java.util.Arrays.copyOfRange(second, 14, 30)));
        assertFalse(java.util.Arrays.equals(java.util.Arrays.copyOfRange(first, 30, 42),
                java.util.Arrays.copyOfRange(second, 30, 42)));
    }

    @Test void oversizedFileRejected() throws Exception {
        Path source = temp.resolve("large");
        try (var file = new java.io.RandomAccessFile(source.toFile(), "rw")) {
            file.setLength(FileService.MAX_BYTES + 1L);
        }
        assertThrows(IOException.class, () -> files.encrypt(source, password));
        assertFalse(Files.exists(files.encryptionOutput(source)));
    }
}
