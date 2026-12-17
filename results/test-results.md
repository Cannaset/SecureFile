# Test Results

**Execution status:** Windows laptop verification completed on 17 December 2026. This document supersedes the preliminary Linux results as the primary evidence for the final project.

## Environment

- OS: Windows (exact version not reported).
- Processor: AMD Ryzen 5 7535HS.
- RAM: 16 GB.
- Java: JDK 21 (project target; exact version during this run not recorded).
- IDE: Visual Studio Code.
- Build tool: Apache Maven (exact version not recorded).
- Test framework: JUnit 5.11.4 (configured dependency).
- Terminal library: JLine 3.27.1 (configured dependency).
- JVM heap, storage type, power mode and background workload: not recorded.
- Git commit: pending final repository tag or hash.

Evidence: student-provided Windows terminal screenshots and original benchmark.csv; the CSV contains 15 measured rows. The application performs one warm-up per size before recording five trials.

## Functional and security results

| ID | Observed outcome | Status | Evidence (test method) |
| --- | --- | --- | --- |
| TC01 | Identical 32-byte derived keys | PASS | derivesConsistent256BitKey |
| TC02 | Different salts yielded different keys | PASS | differentSaltChangesKey |
| TC03 | Restored content matched original; overhead was 58 bytes | PASS | roundTrip |
| TC04 | Wrong password rejected; no output | PASS | wrongPasswordDoesNotPublishPlaintext |
| TC05 | Modified ciphertext and tag each rejected; no output | PASS | ciphertextTamperingRejected; tagTamperingRejected |
| TC06 | Modified nonce and iteration count rejected | PASS | nonceTamperingRejected; invalidIterationCountRejected |
| TC07 | Truncated container rejected; no output | PASS | truncatedFileRejected |
| TC08 | Empty file recovered; container was 58 bytes | PASS | emptyFileRoundTrip |
| TC09 | Missing input rejected | PASS | invalidPathRejected |
| TC10 | Existing destination and source alias denied; contents retained | PASS | overwriteProtection |
| TC11 | Blank password rejected; no output | PASS | blankPasswordRejected; rejectsInvalidSaltAndBlankPassword |
| TC12 | Independent salts and nonces were observed | PASS | repeatedEncryptionUsesFreshSaltAndNonce |
| TC13 | Known SHA-256 digest matched | PASS | knownSha256Vector |
| TC14 | Matching and changed files distinguished; invalid hash rejected | PASS | comparesMatchingAndDifferentFiles; rejectsInvalidReference |
| TC15 | Oversized input rejected | PASS | oversizedFileRejected |
| TC16 | Confirmation mismatch refused; test password not present in terminal output | PASS (Windows TUI) | Password confirmation screenshot |

JUnit Maven Surefire summary: 19 tests run, 19 successful, 0 failures, 0 errors, 0 skipped. BUILD SUCCESS. Windows TUI screenshots additionally show successful encryption and decryption, SHA-256 MATCH, rejection of an incorrect password and a modified ciphertext, overwrite protection, masked input, and mismatched password confirmation. Individual JUnit method outcomes are inferred from the successful class-level summary and the checked-in tests.

### Automated test execution

| Test class | Tests | Failures | Errors | Skipped | Elapsed (s) |
| --- | ---: | ---: | ---: | ---: | ---: |
| CryptoServiceTest | 3 | 0 | 0 | 0 | 1.361 |
| FileServiceTest | 13 | 0 | 0 | 0 | 4.483 |
| HashServiceTest | 3 | 0 | 0 | 0 | 0.037 |
| Total | 19 | 0 | 0 | 0 | 5.881 |

Total Maven build time reported: 26.219 s (includes build overhead, not just test execution).

### Manual Windows TUI observations

| Scenario | Observed outcome | Status |
| --- | --- | --- |
| Encrypt sample.txt | SUCCESS; 159-byte input, 217-byte output; 481.72 ms | PASS |
| Decrypt sample.txt.sfile | SUCCESS; 217-byte input, 159-byte output; 226.63 ms | PASS |
| Compare original.txt and sample.txt | MATCH | PASS |
| Incorrect password | Authentication failed | PASS |
| Modified ciphertext | Authentication failed | PASS |
| Overwrite protection | Existing output rejected | PASS |
| Password confirmation | Mismatch rejected | PASS |
| Masked password | Asterisks displayed instead of password | PASS |

The ciphertext file increased in size by 58 bytes, matching the specified 42-byte authenticated header plus 16-byte GCM tag. The manual elapsed times are single observations, not part of the benchmark averages. The screenshots show the expected error messages; absence of residual output is covered by the automated tests.

## Performance results

Data collected from five measured runs per file size, after one warm-up each. Mean ± sample standard deviation in milliseconds; mean per-trial throughput in MiB/s. All 15 measured round trips verified successfully.

| File size | Trials | Encryption (ms) | Decryption (ms) | Encrypt MiB/s | Decrypt MiB/s |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1 MiB | 5 | 262.35 ± 19.66 | 257.91 ± 10.47 | 3.83 | 3.88 |
| 10 MiB | 5 | 493.31 ± 24.89 | 477.81 ± 7.98 | 20.31 | 20.93 |
| 50 MiB | 5 | 1478.07 ± 11.95 | 1499.74 ± 12.10 | 33.83 | 33.34 |

### Raw benchmark CSV

Source: student-generated `results/benchmark.csv` (unchanged values).

```csv
size_bytes,trial,encrypt_ms,decrypt_ms,encrypt_mib_s,decrypt_mib_s,verified
1048576,1,275.603,266.156,3.628,3.757,true
1048576,2,290.486,271.052,3.443,3.689,true
1048576,3,246.500,245.821,4.057,4.068,true
1048576,4,250.603,255.305,3.990,3.917,true
1048576,5,248.554,251.207,4.023,3.981,true
10485760,1,478.742,476.864,20.888,20.970,true
10485760,2,537.605,468.909,18.601,21.326,true
10485760,3,482.867,471.438,20.710,21.212,true
10485760,4,485.726,484.670,20.588,20.633,true
10485760,5,481.605,487.149,20.764,20.528,true
52428800,1,1472.575,1506.200,33.954,33.196,true
52428800,2,1465.164,1498.573,34.126,33.365,true
52428800,3,1472.148,1487.129,33.964,33.622,true
52428800,4,1494.880,1516.755,33.448,32.965,true
52428800,5,1485.601,1490.035,33.656,33.556,true
```

## Discussion

All 19 automated tests passed and all 15 benchmark round trips had verified=true. Encryption and decryption time increased with file size, while mean per-trial throughput increased from 3.83 and 3.88 MiB/s at 1 MiB to 33.83 and 33.34 MiB/s at 50 MiB, respectively. A plausible explanation is the amortization of the fixed password derivation work over larger payloads. The aggregate timings include key derivation, encryption or decryption, and file I/O, so the individual contribution of PBKDF2 cannot be isolated. Encryption and decryption times were broadly similar at the tested sizes. At 50 MiB both operations took about 1.5 s on average.

The manual example produced a 58-byte container overhead, consistent with the design. Wrong-password and tampering rejection support the intended authentication behavior in these tests. These results demonstrate the tested cases, not a guarantee of security against all attacks. They are specific to the reported device, software configuration and workload. Only three file sizes and five measured repetitions per size were evaluated.

## Reproduction

From the project root, run `mvn clean test`, then `mvn compile exec:java` in an interactive terminal. Choose menu option 4 and confirm the benchmark; the program writes a CSV. The noninteractive alternative is `mvn compile exec:java "-Dexec.args=--benchmark"`; move an existing benchmark.csv before this command. Keep the CSV and screenshots in the repository as evidence and retain the Surefire summary or sanitized reports. Record the exact Java and Maven versions and final commit hash before submission. Never include real passwords or personal files.
