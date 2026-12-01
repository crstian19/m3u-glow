# Releasing M3U Glow

Releases are automated with [releaser-pleaser](https://github.com/apricote/releaser-pleaser).
Nobody bumps a version or pushes a `v*` tag by hand.

## How a release happens

1. `main` takes Conventional Commits only. Pull requests are squash-merged with the pull request
   title as the commit title, so the title is the commit message that counts.
2. `.github/workflows/releaser-pleaser.yml` runs on every push to `main` and opens or updates one
   release pull request: `chore(main): release vX.Y.Z`, from branch
   `releaser-pleaser--branches--main`. It carries the next version, the `CHANGELOG.md` entry and the
   new version on the line marked with `x-releaser-pleaser-version` in the root `build.gradle.kts`.
3. Review it. To change the notes, edit the release pull request description as the pull request
   explains (the changelog section is what becomes the release notes).
4. Merging that pull request **is** the release. releaser-pleaser creates the `vX.Y.Z` tag and the
   GitHub release with the changelog as its notes.
5. The tag triggers `.github/workflows/release.yml`. It builds the signed phone and TV APKs,
   verifies their signatures, writes `SHA256SUMS.txt`, attests the APKs and attaches the APKs, the
   checksums and the R8 mapping files to the release that already exists. It never writes release
   notes.

Which commits release: `feat` bumps the minor version, `fix` the patch, and `!` or
`BREAKING CHANGE:` the major. `chore`, `ci`, `docs`, `refactor` and `test` do not release on their
own.

The first release of the repository is `v1.0.0`: releaser-pleaser starts from `v0.0.0` when no tag
exists, so the change that introduced this workflow landed as a breaking change.

## Repository secrets

Names only; the values live in the password manager.

| Secret | Used by | What it is |
| --- | --- | --- |
| `RELEASER_APP_CLIENT_ID` | `releaser-pleaser.yml` | Client ID of the `crstian19-releaser` GitHub App |
| `RELEASER_APP_PRIVATE_KEY` | `releaser-pleaser.yml` | Private key of the same App |
| `ANDROID_KEYSTORE_BASE64` | `release.yml` | The upload keystore, base64-encoded |
| `ANDROID_KEYSTORE_PASSWORD` | `release.yml` | Keystore password |
| `ANDROID_KEY_ALIAS` | `release.yml` | Key alias inside the keystore |
| `ANDROID_KEY_PASSWORD` | `release.yml` | Password of that key |

The App token exists because a tag pushed with `GITHUB_TOKEN` does not start other workflows; the
release would never be built. Never use a personal access token instead: it expires and breaks
releases silently.

## Creating the upload key

```bash
keytool -genkeypair -v \
  -keystore m3u-glow-release.keystore \
  -alias m3u-glow \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -storetype PKCS12
```

Use a strong password and keep the key. **Back the keystore and its passwords up** in the password
manager. Android only installs updates signed with the same key: losing it means installed users
never receive another update under the same package name.

The keystore is never committed: `*.keystore` and `*.jks` are in `.gitignore`.

## Setting the secrets

```bash
base64 -w 0 m3u-glow-release.keystore | gh secret set ANDROID_KEYSTORE_BASE64 -R crstian19/m3u-glow
gh secret set ANDROID_KEYSTORE_PASSWORD -R crstian19/m3u-glow
gh secret set ANDROID_KEY_ALIAS -R crstian19/m3u-glow
gh secret set ANDROID_KEY_PASSWORD -R crstian19/m3u-glow
```

For the release App:

```bash
gh secret set RELEASER_APP_CLIENT_ID -R crstian19/m3u-glow --body "$(gh api /apps/crstian19-releaser -q .client_id)"
gh secret set RELEASER_APP_PRIVATE_KEY -R crstian19/m3u-glow < /path/to/crstian19-releaser.private-key.pem
```

## Local release builds

With none of the signing variables set, `assembleRelease` signs with the debug key, so local release
builds keep working for testing. With all four of `M3U_GLOW_KEYSTORE_PATH`,
`M3U_GLOW_KEYSTORE_PASSWORD`, `M3U_GLOW_KEY_ALIAS` and `M3U_GLOW_KEY_PASSWORD` set, the release
build uses that key:

```bash
M3U_GLOW_KEYSTORE_PATH=/path/to/m3u-glow-release.keystore \
M3U_GLOW_KEYSTORE_PASSWORD='...' \
M3U_GLOW_KEY_ALIAS=m3u-glow \
M3U_GLOW_KEY_PASSWORD='...' \
./gradlew :app:smartphone:assembleRelease
```

Setting only some of the four is the same as setting none: the build falls back to the debug key.

## Installing a signed release

Every build signed with the debug key must be **uninstalled once** before installing a release
signed with the upload key, because Android refuses an update from a different signer. That applies
to builds installed from artifacts and to local release builds. Back up playlists first.
