# Test Plan

**Status:** Implemented and initially executed; see the actual results for verification scope.

## Functional and security scenarios

Use JUnit 5, temporary directories and synthetic files. Record expected and actual results, pass/fail status and reproducible evidence.

| ID | Scenario | Expected result | Test class |
| --- | --- | --- | --- |
| TC01 | Derive key twice from identical password and salt | Identical 256-bit keys | CryptoServiceTest |
| TC02 | Change salt | Different derived key | CryptoServiceTest |
| TC03 | Encrypt and decrypt sample file | Byte-for-byte identical content | FileServiceTest |
| TC04 | Incorrect password | Rejected; no plaintext output | FileServiceTest |
| TC05 | Modify ciphertext or tag | Rejected; no plaintext output | FileServiceTest |
| TC06 | Modify header, including nonce or iterations | Format rejection or authentication failure | FileServiceTest |
| TC07 | Truncate container | Rejected safely | FileServiceTest |
| TC08 | Empty file | Successful round trip | FileServiceTest |
| TC09 | Missing input | Clear error; no unexpected output | FileServiceTest |
| TC10 | Destination already exists or aliases source | Refused; original unchanged | FileServiceTest |
| TC11 | Blank password | Refused | FileServiceTest |
| TC12 | Repeated encryption of the same file and password | Fresh salt and nonce; different containers | FileServiceTest |
| TC13 | SHA-256 known vector: ASCII abc | ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad | HashServiceTest |
| TC14 | Compare identical and changed files | Match and mismatch respectively | HashServiceTest |
| TC15 | File exceeds configured limit | Rejected before large allocation | FileServiceTest |
| TC16 | Password confirmation mismatch / masked input | Refused / no visible password | Interactive TUI smoke test |

## Performance methodology

Benchmark synthetic files of 1, 10 and 50 MiB (1 MiB = 1,048,576 bytes), five measured repetitions per size after one warm-up. Use the same device and parameters. Time end-to-end encryption and decryption separately with System.nanoTime; include key derivation and file I/O, exclude synthetic input generation. Verify each round trip; do not report failed runs as successful measurements. Record OS, CPU, RAM, JDK and JVM heap configuration.

Export `results/benchmark.csv` with columns `size_bytes,trial,encrypt_ms,decrypt_ms,encrypt_mib_s,decrypt_mib_s,verified`. Calculate throughput using plaintext MiB divided by elapsed seconds. Summarize means and variability; explain that the fixed PBKDF2 cost and I/O influence results. No performance thresholds are claimed.

## Execution and evidence

Run `mvn test` and retain the relevant Surefire reports or sanitized excerpts. Run the benchmark from the TUI. Use [test results](../results/test-results.md) to record real observations. Tests must be conducted in an owned or authorized environment. Network attacks are outside scope because this application has no network service.
