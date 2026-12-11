# Signing

The Your Files release key is not in this repo and must never be.

## Where it lives

| Copy | What it is | Where |
| --- | --- | --- |
| Private Drive folder | `yourfiles-release.jks`, `yourfiles-keystore.properties`, this note | the apps keystore folder in the owner's Drive |
| Repo secrets | `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | Bilal140202/Your-Files-Redesign, Actions secrets |
| Vault | the keystore password as a saved login | vault entry "Your Files release keystore password" |

The Drive folder holds the key and this note but deliberately no `keystore.properties`: the password is kept in the vault entry and in the repo secrets, never as plaintext next to the key. To rebuild the properties file, read the password from the vault entry and write `storeFile`, `storePassword`, `keyAlias=yourfiles`, `keyPassword`.

## Identity

- Alias: `yourfiles`
- Algorithm: RSA 2048, self-signed, valid 10000 days
- Certificate SHA-256:
  `1F:31:77:C5:E6:FD:D8:3B:4F:D5:2C:E4:31:89:F6:C0:38:C0:DE:F1:C3:D3:56:A8:26:8B:AA:6B:7E:82:36:48`

This key was created on 2026-12-11. An older `yourfiles-release.jks` sits in the same Drive folder; its password was never recorded anywhere, so it cannot be used and this new key replaces it. No published APK was ever signed with the old one, so nothing needs re-signing.

## How CI signs

`.github/workflows/ci.yml` decodes `KEYSTORE_BASE64` to `yourfiles-release.jks` at the repo root and writes `keystore.properties` (storeFile, storePassword, keyAlias, keyPassword) from the other three secrets. `app/build.gradle` reads that file for the release signing config. The pipeline then prints the APK's certificate with apksigner so the signature is visible in the log.

## Local builds

Copy `keystore.properties.example` to `keystore.properties`, point `storeFile` at your copy of the key, and fill in the passwords. Without that file the release build is unsigned, and an unsigned release APK cannot be installed.

## If the key is lost

Every published APK becomes un-updatable: the Play Store rejects the update and sideloaded installs fail with a signature mismatch. There is no recovery short of a new applicationId. Keep all three copies current.
