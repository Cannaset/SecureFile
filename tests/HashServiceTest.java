import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class HashServiceTest {
    @TempDir Path temp;
    private final HashService hashes = new HashService();

    @Test void knownSha256Vector() throws Exception {
        Path file = Files.writeString(temp.resolve("abc"), "abc");
        String expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        assertEquals(expected, hashes.sha256(file));
        assertTrue(hashes.verify(file, expected.toUpperCase(java.util.Locale.ROOT)));
    }

    @Test void comparesMatchingAndDifferentFiles() throws Exception {
        Path a = Files.writeString(temp.resolve("a"), "abc");
        Path b = Files.writeString(temp.resolve("b"), "abc");
        assertTrue(hashes.compare(a, b));
        Files.writeString(b, "changed");
        assertFalse(hashes.compare(a, b));
        assertFalse(hashes.verify(b, hashes.sha256(a)));
    }

    @Test void rejectsInvalidReference() throws Exception {
        Path file = Files.writeString(temp.resolve("abc"), "abc");
        assertThrows(IllegalArgumentException.class, () -> hashes.verify(file, "bad"));
    }
}
