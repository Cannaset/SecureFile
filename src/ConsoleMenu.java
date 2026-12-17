import java.nio.file.*;
import java.util.Arrays;
import org.jline.reader.*;
import org.jline.terminal.Terminal;

/** English terminal menu; never intentionally echoes password characters. */
public final class ConsoleMenu {
    private final Terminal terminal;
    private final LineReader reader;
    private final FileService files = new FileService();
    private final HashService hashes = new HashService();
    private final BenchmarkService benchmark = new BenchmarkService();
    private final boolean color;

    public ConsoleMenu(Terminal terminal) {
        this.terminal = terminal;
        this.reader = LineReaderBuilder.builder().terminal(terminal).build();
        reader.setVariable(LineReader.DISABLE_HISTORY, true);
        this.color = !terminal.getType().startsWith("dumb") && System.getenv("NO_COLOR") == null;
    }

    public void run() {
        while (true) {
            try {
                heading("SECUREFILE | Password-Based File Encryption");
                line("[1] Encrypt File");
                line("[2] Decrypt File");
                line("[3] File Integrity");
                line("[4] Performance Benchmark");
                line("[5] About");
                line("[0] Exit");
                switch (reader.readLine("Select an option: ").strip()) {
                    case "1" -> crypt(true);
                    case "2" -> crypt(false);
                    case "3" -> integrity();
                    case "4" -> benchmark();
                    case "5" -> about();
                    case "0" -> { line("Goodbye."); return; }
                    default -> line("Invalid option.");
                }
            } catch (EndOfFileException e) {
                return;
            } catch (UserInterruptException e) {
                line("Operation cancelled.");
            } catch (Exception e) {
                line(style("ERROR: " + safe(e.getMessage()), "31"));
            }
        }
    }

    private void crypt(boolean encrypt) throws Exception {
        heading(encrypt ? "ENCRYPT FILE" : "DECRYPT FILE");
        Path source = path("Path: ");
        Path output = encrypt ? files.encryptionOutput(source) : files.decryptionOutput(source);
        line("Output: " + safe(output.toString()));
        if (!Files.isRegularFile(source)) throw new java.io.IOException("Input file does not exist.");
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) {
            throw new java.io.IOException("Output already exists; move or rename it first.");
        }
        char[] password = reader.readLine("Password: ", '*').toCharArray();
        try {
            if (encrypt) {
                char[] confirmation = reader.readLine("Confirm password: ", '*').toCharArray();
                try {
                    if (!Arrays.equals(password, confirmation)) {
                        line("Passwords do not match.");
                        return;
                    }
                } finally { Arrays.fill(confirmation, '\0'); }
            }
            line("Processing... please wait.");
            FileService.Result result = encrypt ? files.encrypt(source, password) : files.decrypt(source, password);
            line(style("SUCCESS", "32"));
            line("Saved: " + safe(result.output().toString()));
            line(String.format(java.util.Locale.ROOT, "Input: %,d bytes | Output: %,d bytes | %.2f ms",
                    result.inputBytes(), result.outputBytes(), result.elapsedMs()));
        } finally { Arrays.fill(password, '\0'); }
    }

    private void integrity() throws Exception {
        heading("FILE INTEGRITY");
        line("[1] Calculate SHA-256");
        line("[2] Compare two files");
        line("[3] Verify a reference hash");
        switch (reader.readLine("Select: ").strip()) {
            case "1" -> line("SHA-256: " + hashes.sha256(path("File: ")));
            case "2" -> line(hashes.compare(path("First file: "), path("Second file: "))
                    ? "MATCH" : "MISMATCH");
            case "3" -> {
                Path file = path("File: ");
                line(hashes.verify(file, reader.readLine("Expected SHA-256: ").strip())
                        ? "MATCH" : "MISMATCH");
            }
            default -> line("Returning to menu.");
        }
        line("A digest is meaningful against tampering only with a trusted reference.");
    }

    private void benchmark() throws Exception {
        heading("PERFORMANCE BENCHMARK");
        line("Synthetic files: 1, 10 and 50 MiB. Five trials each, plus warm-up.");
        Path output = Path.of("results", "benchmark.csv");
        if (Files.exists(output)) {
            output = Path.of("results", "benchmark-" + System.currentTimeMillis() + ".csv");
        }
        if (!reader.readLine("Run benchmark? [y/N]: ").strip().equalsIgnoreCase("y")) return;
        line("Saved: " + benchmark.run(output, this::line));
    }

    private void about() {
        heading("ABOUT");
        line("AES-256-GCM | PBKDF2-HMAC-SHA256 (600,000 iterations) | SHA-256");
        line("50 MiB plaintext limit. Original files are not deleted.");
        line("Use strong, unique passwords. No password recovery.");
        line("Educational prototype; not independently security audited.");
    }

    private Path path(String prompt) {
        String input = reader.readLine(prompt).strip();
        if (input.length() >= 2 && input.startsWith("\"") && input.endsWith("\"")) {
            input = input.substring(1, input.length() - 1);
        }
        if (input.isBlank()) throw new IllegalArgumentException("Path cannot be blank.");
        return Path.of(input);
    }

    private String safe(String text) {
        return text == null ? "Operation failed." : text.replaceAll("[\\p{Cntrl}]", "?");
    }

    private String style(String text, String code) {
        return color ? "\033[" + code + "m" + text + "\033[0m" : text;
    }

    private void heading(String title) {
        line("");
        line(style("==============================================", "36"));
        line(style(title, "1;36"));
        line(style("==============================================", "36"));
    }

    private void line(String text) {
        terminal.writer().println(text);
        terminal.writer().flush();
    }
}
