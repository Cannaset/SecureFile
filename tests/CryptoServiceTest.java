import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {
    private final CryptoService crypto = new CryptoService();
    private final char[] password = "test-password".toCharArray();

    @Test void derivesConsistent256BitKey() throws Exception {
        byte[] salt = new byte[16];
        byte[] key = crypto.deriveKey(password, salt);
        assertEquals(32, key.length);
        assertArrayEquals(key, crypto.deriveKey(password, salt));
    }

    @Test void differentSaltChangesKey() throws Exception {
        byte[] salt1 = new byte[16], salt2 = new byte[16];
        salt2[0] = 1;
        assertFalse(java.util.Arrays.equals(crypto.deriveKey(password, salt1),
                crypto.deriveKey(password, salt2)));
    }

    @Test void rejectsInvalidSaltAndBlankPassword() {
        assertThrows(IllegalArgumentException.class, () -> crypto.deriveKey(password, new byte[1]));
        assertThrows(IllegalArgumentException.class, () -> crypto.deriveKey("  ".toCharArray(), new byte[16]));
    }
}
