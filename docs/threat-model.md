# Threat Model

**Status:** Implemented controls and assumptions; not a security audit.

## Scope and assets

The prototype protects local file contents against an adversary who obtains or modifies an encrypted container. Assets include plaintext, passwords, derived keys and authenticated container contents. The trusted environment consists of the user's operating system, Java runtime and application dependencies during processing.

| Threat | Implemented control | Residual limitation |
| --- | --- | --- |
| Unauthorized file reading | AES-256-GCM | Weak passwords remain guessable. |
| Offline password guessing | Random salt and PBKDF2 (600,000 iterations) | No online rate limit can stop offline guessing. |
| Ciphertext or tag tampering | GCM tag verification | Deletion or rollback is not prevented. |
| Header modification | AAD authentication and strict format validation | Invalid headers can cause safe rejection before authentication. |
| Wrong password | Reject failed authentication without publishing plaintext | No password recovery. |
| Accidental overwrite | Non-replacing output and path validation | Users must manage conflicting files manually. |
| Malformed or oversized input | Fixed parameters and bounded file sizes | Resource limits are prototype-specific. |
| Password exposure | Masked input; no logging or persistence | Malware and memory inspection are outside scope. |

## Security requirements

Generate independent salt and nonce values with SecureRandom for each encryption; never deliberately reuse a nonce with the same key. Authenticate all header bytes. Do not expose unauthenticated plaintext. Keep the source file unchanged. Do not record passwords or keys in logs, CSV or Git. Use long, unique passphrases and trusted reference hashes.

## Limitations

Output staging may leave plaintext temporary files after a crash; Java cannot guarantee complete memory erasure. Concurrency and filesystem races against local adversaries are outside the tested threat model. The original files remain plaintext unless the user handles them separately.

SecureFile does not protect against compromised endpoints, keyloggers, privileged local attackers or weak passwords. Original plaintext remains on disk after encryption; secure deletion is not provided. Filenames and approximate content lengths remain visible. SHA-256 alone cannot authenticate an untrusted reference. This is an educational prototype, not independently audited production software.
