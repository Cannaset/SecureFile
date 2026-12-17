import java.io.IOException;
import java.nio.file.*;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;

/** Reproducible local measurements using disposable synthetic fixtures. */
public final class BenchmarkService {
    private final FileService files = new FileService();
    private final HashService hashes = new HashService();

    public Path run(Path output, Consumer<String> progress)
            throws IOException, GeneralSecurityException {
        Path directory = Files.createTempDirectory("securefile-bench-");
        char[] password = "synthetic-benchmark-only".toCharArray();
        StringBuilder csv = new StringBuilder(
                "size_bytes,trial,encrypt_ms,decrypt_ms,encrypt_mib_s,decrypt_mib_s,verified\n");
        try {
            for (int mib : new int[]{1, 10, 50}) {
                Path original = directory.resolve("input.bin");
                Path encrypted = directory.resolve("input.bin.sfile");
                Path restored = directory.resolve("restored.bin");
                // Deterministic synthetic data, not user files.
                try (var out = Files.newOutputStream(original)) {
                    byte[] block = new byte[1024 * 1024];
                    new java.util.Random(42).nextBytes(block);
                    for (int i = 0; i < mib; i++) out.write(block);
                }
                for (int trial = 0; trial <= 5; trial++) {
                    progress.accept(mib + " MiB | " + (trial == 0 ? "warm-up" : "trial " + trial + "/5"));
                    var enc = files.encrypt(original, encrypted, password);
                    var dec = files.decrypt(encrypted, restored, password);
                    boolean verified = hashes.compare(original, restored);
                    if (!verified) throw new IOException("Benchmark round-trip mismatch.");
                    if (trial > 0) {
                        csv.append(String.format(Locale.ROOT, "%d,%d,%.3f,%.3f,%.3f,%.3f,%b%n",
                                mib * 1024L * 1024L, trial, enc.elapsedMs(), dec.elapsedMs(),
                                mib * 1000.0 / enc.elapsedMs(), mib * 1000.0 / dec.elapsedMs(), verified));
                    }
                    Files.delete(encrypted);
                    Files.delete(restored);
                }
                Files.delete(original);
            }
            Path absolute = output.toAbsolutePath();
            Files.createDirectories(absolute.getParent());
            Files.writeString(absolute, csv, StandardOpenOption.CREATE_NEW);
            return absolute;
        } finally {
            Arrays.fill(password, '\0');
            try (var entries = Files.list(directory)) {
                for (Path path : entries.toList()) Files.deleteIfExists(path);
            }
            Files.deleteIfExists(directory);
        }
    }
}
