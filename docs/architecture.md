# System Architecture

**Status:** Implemented prototype; verification scope is recorded in the results document.

SecureFile uses the default (unnamed) Java package to keep this small individual project manageable. Maven is configured to compile application classes from `src/` and test classes from `tests/`. Do not add package declarations to these classes.

```mermaid
flowchart TD
    U[User] --> M[Main / ConsoleMenu]
    M --> F[FileService]
    M --> H[HashService]
    M --> B[BenchmarkService]
    B --> F
    F --> C[CryptoService]
    F --> D[Local files]
    H --> D
    B --> R[CSV results]
```

| Class | Responsibility |
| --- | --- |
| Main | Initialize the terminal and start the menu. |
| ConsoleMenu | JLine input, masked passwords, validation messages and navigation. |
| CryptoService | Secure random values, PBKDF2 key derivation and AES-GCM operations. |
| FileService | Container parsing, authenticated header, file I/O and safe output handling. |
| HashService | SHA-256 fingerprints and comparisons. |
| BenchmarkService | Synthetic workloads, timings and CSV output. |

## Encryption and decryption

Encryption validates the input and destination, generates a fresh salt and nonce, derives a key from the password, serializes the header, authenticates the header as AAD, encrypts the file and writes the container without replacing existing files. Decryption validates the header and bounds, derives the same key, authenticates the header and ciphertext, and publishes the plaintext only after successful tag verification. Wrong passwords and tampering produce a generic authentication error.

The prototype uses bounded in-memory processing with a 50 MiB plaintext limit. FileService checks file size and caps reads; use a JVM heap of at least 512 MiB for benchmarks. CryptoService calls Cipher.doFinal; FileService only writes decrypted plaintext after authentication. It stages output in a temporary file in the destination directory, cleans it up on failure and moves it without requesting replacement. Existing destinations and source/output aliasing are rejected. Password arrays and temporary derived key bytes are cleared where feasible; JLine returns a String and Java cannot guarantee erasure of all copies. Temporary plaintext may remain after an abrupt interruption; filesystem race resistance is not guaranteed against privileged or concurrent local attackers.

## Version 1 container format

All numeric fields are big-endian. The exact serialized 42-byte header is supplied as AES-GCM additional authenticated data (AAD).

| Offset | Field | Bytes | Value |
| ---: | --- | ---: | --- |
| 0 | Magic | 8 | ASCII `SFILE001` |
| 8 | Version | 1 | 1 |
| 9 | KDF ID | 1 | 1 = PBKDF2-HMAC-SHA256 |
| 10 | Iterations | 4 | 600000 |
| 14 | Salt | 16 | Fresh random bytes |
| 30 | Nonce | 12 | Fresh random bytes |
| 42 | Ciphertext | Variable | Encrypted file bytes |
| End - 16 | Tag | 16 | GCM authentication tag |

Minimum container size is 58 bytes; maximum is 50 MiB + 58 bytes. Reject incorrect magic, unsupported versions, unexpected iteration counts and invalid lengths before key derivation. Fixed iterations avoid unbounded attacker-controlled KDF work. Passwords, keys and original filenames are not stored in the header. File length and external filename are observable.

## Implementation dependencies

Java JCA provides `PBKDF2WithHmacSHA256`, `AES/GCM/NoPadding`, `SHA-256` and `SecureRandom`. JLine handles terminal interaction; JUnit handles tests. No custom cryptographic primitives are required.
