import java.nio.file.Path;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

public final class Main {
    public static void main(String[] args) throws Exception {
        // Noninteractive mode for reproducible benchmarks; no password arguments.
        if (args.length == 1 && args[0].equals("--benchmark")) {
            Path csv = new BenchmarkService().run(Path.of("results", "benchmark.csv"), System.out::println);
            System.out.println("Benchmark saved: " + csv);
            return;
        }
        try (Terminal terminal = TerminalBuilder.builder().system(true).dumb(false).build()) {
            new ConsoleMenu(terminal).run();
        } catch (java.io.IOException e) {
            System.err.println("An interactive terminal is required. Open the VS Code integrated terminal.");
        }
    }
}
