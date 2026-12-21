# Security

## Security checks

GitHub Actions runs CodeQL on Java, JavaScript and C# for pushes and pull requests to `main`. Findings appear in the repository's code scanning results. The workflow also runs the bridge's pairing and session tests. CodeQL's build-free Java analysis may omit generated code and cannot analyze Kotlin in this mode.

Dependabot checks Gradle dependencies and GitHub Actions weekly. Review and test its pull requests before merging. These checks do not change the app's runtime behavior.

On Windows, run `scripts/security-check.ps1` for the bridge security tests. Add `-AndroidLint` to also run Android Lint with the local Gradle and Android SDK installation. Lint currently reports existing errors, primarily `WrongConstant`, and exits unsuccessfully until they are reviewed.

For deeper reviews, MobSF can inspect an APK locally. Use ZAP only against an isolated test environment you control, since active scans can send disruptive requests. Garak targets language models and is useful only if a model integration is added. Keep credentials, signing keys and pairing data out of external scanners.

## Local connection

RemoteQueue exposes a TLS bridge on the selected private IPv4 address (TCP 8787) and responds to local discovery on UDP 8788. Android pins the bridge certificate fingerprint. Pair only on a trusted network and prefer scanning the QR shown on your own PC. The short PIN uses discovery and is less suitable on an untrusted network. A paired device can control the game until the PC generates new codes. Disconnect devices you no longer trust by generating new codes.

The bridge reads local Riot client credentials to access loopback APIs. Certificate verification is disabled only for these fixed loopback requests because the client uses a self-signed certificate. Remote Riot requests use normal TLS verification. The game interfaces may change and may be subject to Riot's terms.

## Updates and distribution

Android verifies the downloaded APK hash, package, version and signing certificate against the installed app. Installation requires Android's user approval. Existing builds use a certificate named CN=Debug. Protect and back up the existing signing key privately to preserve update compatibility. Moving to a different signing identity requires a planned migration.

Windows verifies the GitHub release hash and restricts extracted files. This hash comes from the same GitHub release as the download and does not protect against a compromised repository account. When the installed executable is signed, the updater also requires a valid Authenticode signature from the same certificate. Legacy unsigned installations still accept hash-verified updates.

Use `windows/build.ps1 -SigningThumbprint <certificate-thumbprint>` with a trusted code-signing certificate in the current user's certificate store. The build timestamps the signature. Certificate renewal requires a planned migration because the updater pins the certificate thumbprint. Keep release access protected with MFA and sign releases in a protected environment.

## Antivirus reports

Detection results vary by vendor and can change. Scan the final release files, verify their hashes and signatures, and submit confirmed false positives directly to the detecting vendors. VirusTotal aggregates vendor results and may share uploaded files with security partners. Never upload keys, pairing data or private logs.

Report security issues privately to the repository maintainer through GitHub's private vulnerability reporting if available. Avoid including credentials in reports.
