# SecureFile

**Password-Based File Encryption | Java 21 | Terminal Application**

> Development status: implemented academic prototype. All six application classes and three JUnit test classes are populated. See the [test results](results/test-results.md) for actual verification and limitations.

SecureFile is an individual academic prototype for the Cryptography and Information Security final project. It aims to protect local files from unauthorized reading and detect modifications to encrypted data using authenticated encryption. No server, account or database is required.

## Features

| Menu | Purpose |
| --- | --- |
| Encrypt File | Protect a local file using a confirmed, masked password. |
| Decrypt File | Restore a `.sfile` container after authentication succeeds. |
| File Integrity | Calculate SHA-256 or compare two file fingerprints. |
| Performance Benchmark | Measure encryption and decryption times and export CSV. |
| About | Display application and cryptographic information. |
| Exit | Close the application. |

Input validation, overwrite protection, clear error messages, processing indicators and elapsed time are integrated into the main operations. Password generation, batch processing and custom output paths are outside this version's scope.

## Cryptographic design

- AES-256-GCM: authenticated file encryption, 128-bit tag.
- PBKDF2-HMAC-SHA256: password-based key derivation, 600,000 iterations, 16-byte random salt, 32-byte derived key.
- SHA-256: independent file fingerprinting; not a substitute for GCM authentication.
- Java SecureRandom: fresh salt and 12-byte nonce for each encryption.

See [architecture](docs/architecture.md) for the container layout and [threat model](docs/threat-model.md) for assumptions and limitations.

## Project layout

```text
src/  # Six application classes
tests/  # Three JUnit test classes
docs/                        # Design, security and test plan
examples/                    # Non-sensitive sample input
results/                     # Actual test evidence
```

## Development setup (VS Code on Windows)

1. Extract the archive and open the `SecureFile` folder containing `pom.xml` in VS Code.
2. Install Microsoft's Extension Pack for Java from the Extensions panel.
3. Open Terminal > New Terminal and verify `java -version`, `javac -version` and `mvn -version`. JDK 21 is the configured target. If Maven is missing, install Apache Maven 3.9.x, add its `bin` directory to PATH, set JAVA_HOME to the JDK directory if necessary, and restart VS Code. See https://maven.apache.org/install.html.
4. Run `mvn validate` and then `mvn test`. The first dependency download needs internet access. Expect 19 JUnit tests; review the test output for any failures.
5. To launch, run `mvn compile exec:java` in an interactive terminal. JLine supplies masked password input and terminal styling; ANSI styling should degrade gracefully when unsupported.

Run from an interactive terminal (not the Debug Console or output panel). A JDK 21 installation is required for Maven compilation. For the 50 MiB benchmark, ensure at least 512 MiB of JVM heap and sufficient free disk space. On Windows PowerShell, set `$env:MAVEN_OPTS = "-Xmx512m"` if needed.

## User manual

- **Encrypt:** Select option 1, enter an existing file path, enter and confirm a password. The default output is the source path plus `.sfile`. The original is retained; use a strong unique passphrase.
- **Decrypt:** Select option 2, enter a `.sfile` path and the original password. The default output removes the final `.sfile` suffix; if the destination exists, refuse the operation and ask the user to move or rename the conflicting file first.
- **Integrity:** Select option 3 and choose a single file hash or compare two files or verify a trusted reference hash. Only a trusted reference digest can support a meaningful integrity comparison against malicious changes.
- **Benchmark:** Select option 4 to process generated synthetic files and export measured data to `results/benchmark.csv` (or a timestamped filename if the first CSV already exists). Do not use personal files.
- **About / Exit:** Select option 5 or 0.

Never enter passwords through command-line arguments or commit passwords, keys or private files. Use disposable test data during development.

## Testing and submission

Follow [test plan](docs/test-plan.md) and record actual outcomes in [test results](results/test-results.md). The final repository should be accessible to the lecturer and identify a final commit or tag. Submit the repository URL and four-page conference-style PDF through the required course channel. The RTM recommends English, IEEE two-column format and at least eight relevant references; include an architecture diagram, test results table and repository version. No publication is required. Obtain lecturer approval for the password-based file encryption topic.

## Verification status

The Windows evaluation on the student’s AMD Ryzen 5 7535HS laptop with 16 GB RAM recorded Maven BUILD SUCCESS, with 19 JUnit tests passed, no failures, no errors and no skipped tests. Manual Windows TUI tests confirmed the expected encryption, decryption, SHA-256 comparison, wrong-password and tampering rejection, overwrite protection, and password confirmation behavior. All 15 benchmark round trips verified successfully. The raw CSV and summaries are documented in [test results](results/test-results.md). These tests establish observed behavior within their scope, not independent security certification.

To reproduce the benchmark without navigating the menu: `mvn compile exec:java "-Dexec.args=--benchmark"`. Move any existing results/benchmark.csv first; the noninteractive command does not replace it.

## Academic integrity and AI disclosure

Generative AI (ChatGPT) was used to assist with system design,
source code implementation, test development, troubleshooting,
and technical documentation.

The author (Kanaya Salsabila Humaira, F1D02410061) 
reviewed and verified the source code, conducted
functional and security testing, executed automated unit tests,
and performed performance benchmarking on a local Windows
environment.

All reported empirical results are based on actual test
executions. The author takes full responsibility for the
accuracy and integrity of the final project.