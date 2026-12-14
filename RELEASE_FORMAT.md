# Storm Music — GitHub Release & Changelog Format

Use this format for every future GitHub push, changelog entry, and GitHub Release.

## Changelog Style (`+`, `-`, `=`)

Keep release notes clean, scannable, and minimal — no bloated paragraphs or emoji clutter.
Use only three prefixes inside a fenced `diff` block (or plain bullet lines):

- `+` Added (new features, screens, options, credits)
- `=` Changed / Fixed / Improved (bug fixes, optimizations, UI updates, defaults)
- `-` Removed (dropped features, deleted assets, hidden WIP items)

### Template

```diff
+ Added ...
+ Added ...

= Fixed ...
= Improved ...

- Removed ...
```

## Release Versioning & Publishing Checklist

1. **Bump Version** in root `build.gradle.kts`:
   - Increment `stormVersionCode`
   - Set `stormVersionName` (no `v` prefix, e.g. `"0.6.0"`)
   - Set `stormBetaSuffix` (`""` for full Release, `"Beta"` for pre-release)
2. **Update `CHANGELOG.md`** with the new release at the top using the `+` / `=` / `-` format.
3. **Build Signed Prod Release APKs**:
   - Run `.\gradlew.bat :app:assembleProdRelease`
   - Output APKs live under `app/build/outputs/apk/prod/release/`
4. **Name Release Assets** so Storm's in-app updater (`AppUpdateChecker`) picks them up automatically:
   - `Storm-<version>-universal.apk`
   - `Storm-<version>-arm64-v8a.apk`
   - `Storm-<version>-armeabi-v7a.apk`
   - `Storm-<version>-x86_64.apk`
5. **Commit, Tag & Push**:
   - Commit clean tracked changes (never commit untracked scratch folders or `keystore.properties`)
   - Push `main` and create tag `v<version>` (e.g. `v0.6.0`)
6. **Publish GitHub Release**:
   - Mark as **Latest** (`make_latest: "true"`, `prerelease: false` for Release builds)
   - Upload the named `Storm-<version>-*.apk` assets
   - Paste the `+` / `=` / `-` changelog as the release body
