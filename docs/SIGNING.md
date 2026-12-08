# Signing

Origin Agent publishes APKs through GitHub Releases. A publishable APK must be signed with a
release key that the project controls; the debug key is only a local and CI convenience.

## Keys and secrets

Never commit a keystore, password or `keystore.properties`. `.gitignore` already excludes
`*.jks`, `*.keystore`, `keystore.properties` and `*.gpg`.

Generate a release key once, outside the repository:

```bash
keytool -genkeypair \
  -keystore origin-release.jks \
  -alias origin \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Origin Labs, O=OneOrigin, C=US"
```

Store the keystore, alias and passwords in a password manager and in the repository's
encrypted CI secrets. Losing the key prevents updates to an already installed release.

## Environment variables

`app/build.gradle.kts` reads these at configuration time:

| Variable | Purpose |
|---|---|
| `ORIGIN_KEYSTORE_PATH` | Path to a keystore file available to the build |
| `ORIGIN_KEYSTORE_BASE64` | Base64-encoded keystore, decoded into `build/` (CI-friendly) |
| `ORIGIN_KEYSTORE_PASSWORD` | Keystore password |
| `ORIGIN_KEY_ALIAS` | Key alias inside the keystore |
| `ORIGIN_KEY_PASSWORD` | Key password |

Provide either `ORIGIN_KEYSTORE_PATH` or `ORIGIN_KEYSTORE_BASE64`, plus the three credential
values. When all values are present, the release build uses the release key. When any value is
missing, the build falls back to the debug key and prints a warning for release tasks, so local
and CI builds keep working.

```bash
export ORIGIN_KEYSTORE_PATH="$HOME/keys/origin-release.jks"
export ORIGIN_KEYSTORE_PASSWORD='…'
export ORIGIN_KEY_ALIAS='origin'
export ORIGIN_KEY_PASSWORD='…'
bash ./gradlew assembleRelease
```

For CI, encode once and store as a secret:

```bash
base64 -w0 origin-release.jks
```

Then set `ORIGIN_KEYSTORE_BASE64`, `ORIGIN_KEYSTORE_PASSWORD`, `ORIGIN_KEY_ALIAS` and
`ORIGIN_KEY_PASSWORD` as repository secrets. The release workflow passes them to Gradle.

## Verify an APK

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
```

The first command must show the Origin release certificate, not `CN=Android Debug`. The second
hash is what goes into the release `SHA256SUMS.txt`.

## Rules

- A release is publishable only when `apksigner` reports the release certificate.
- Rotate a compromised key immediately and publish a signed security notice.
- Never add `signingConfig = signingConfigs.getByName("debug")` as a deliberate release path.
- F-Droid builds are signed by F-Droid; do not reuse the GitHub Release key there.
