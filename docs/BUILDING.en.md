[中文](BUILDING.md) | [English](BUILDING.en.md)

# Building and Source Guide (1.0.0)

## 0. Prerequisites

- **JDK**: **JDK 17 LTS** is recommended (CI uses Temurin 17); the project targets Java 8 bytecode (`maven.compiler.release=8`), and newer JDKs can usually build it too.
- **Maven**: use the repository's Maven Wrapper (`./mvnw`, Maven 3.9.11); no system Maven installation is required.
- **Python 3**: used for the release guard, generating release zip/checksum files, and generating the API function table.
- Game files or game classes are not required to run `./mvnw clean test`. `sheep-api` and the Mixin examples disable the Sponge Mixin annotation processor via Maven Compiler's `<proc>none</proc>` (that processor auto-discovers and requires target game classes and is only used for obfuscation mappings); runtime Mixin is unaffected, and target/contract verification is handled by optional offline fixture tests.

```bash
cd sheep-loader
./mvnw clean test                # clean build + all unit tests (no game files required)
bash scripts/package.sh          # mvn package + assemble release/sheep-loader-1.0.0 + release guard + generate zip/checksum files
```

### Offline Game Fixture Tests (Optional)

`HookTransformerTest`, `AdapterGeneratorTest`, and `GameContractTest` run automatically when game builds exist at their default paths; otherwise JUnit marks them as skipped. In other environments, use the environment variable `SHEEP_TEST_GAME_FIXTURES` or system property `-Dsheep.test.game.fixtures=<path1>:<path2>` (use `;` on Windows; comma-separated is also supported) to point to legally owned `aoh3.exe` / `game.jar` copies. If the variable is explicitly set but no readable file exists, the tests fail instead of silently skipping. **Do not commit game files to the repository.**

Fixture tests in `./mvnw test` show as skipped in CI by default; CI still runs all unit tests that do not depend on game files. Use `./mvnw -Dsheep.test.game.fixtures=... test` in a private environment with legal game copies to run the full offline contract tests.

Modules:

| Module | Purpose |
|---|---|
| `sheep-loader` | Agent, Mixin integration, core hooks, overlay, mod resolution, adapter resources |
| `sheep-api` | API mod (events/accessors/UI/Mixins) |
| `sheep-installer` | Install/doctor/uninstall + launch script templates |
| `examples/example-code-mod` | API example depending on sheep-api (source repository only; not distributed in release packages) |
| `examples/example-mixin-mod` | Pure Mixin example (source repository only; not distributed in release packages) |
| `examples/example-data-mod` | Data patch example (source repository only; not distributed in release packages) |
| `examples/gauntlet-mod` | `sheep.gauntlet` minefield test Mod (shared PC/Android probes + rules/scripts/data; source repository only) |
| `examples/gauntlet-mixin-mod` | `sheep.gauntlet.mixin` PC-only Mixin annotation/injection-point probes (source repository only) |
| `examples/gauntlet-android-mod` | `sheep.gauntlet.android` Android DEX probes (requires `pack-mod` from `sheep-loader-android`; source repository only) |
| `runtime-libs/` | Mixin/ASM runtime libraries packaged into `payload/lib/` |
| `adapters/` | Version adapter JSON files |

See [Third-party notices](THIRD_PARTY.en.md) for third-party notices.

---

## 1. Obtaining `runtime-libs/` (Not Committed to the Source Repository)

`runtime-libs/` contains third-party Mixin/ASM jars governed by their respective licenses and is not included in the source repository. Before running `scripts/package.sh`, place these 6 files in it:

```text
runtime-libs/
├─ sponge-mixin-0.15.5.jar      # net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
├─ asm-9.6.jar                  # org.ow2.asm:asm:9.6
├─ asm-tree-9.6.jar
├─ asm-commons-9.6.jar
├─ asm-util-9.6.jar
└─ asm-analysis-9.6.jar
```

How to obtain them (requires access to Maven Central and FabricMC Maven):

```bash
cd sheep-loader-repo   # repository root
mkdir -p runtime-libs
./mvnw -q dependency:get -Dartifact=net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
cp "$HOME/.m2/repository/net/fabricmc/sponge-mixin/0.15.5+mixin.0.8.7/sponge-mixin-0.15.5+mixin.0.8.7.jar" \
   runtime-libs/sponge-mixin-0.15.5.jar
for a in asm asm-tree asm-commons asm-util asm-analysis; do
  ./mvnw -q dependency:get -Dartifact=org.ow2.asm:$a:9.6
  cp "$HOME/.m2/repository/org/ow2/asm/$a/9.6/$a-9.6.jar" runtime-libs/
done
```

You can also copy these 6 jars directly from the `payload/lib/` directory of an existing local 1.0.0 release package into `runtime-libs/`. See [Third-party notices](THIRD_PARTY.en.md) for detailed dependencies and licenses.

## 2. Release Package Verification and Archiving

The release guard `scripts/verify-release.py` inspects all files/apk/jar: it rejects game directories, `aoc/**`/`com/badlogic/**` game classes, and game assets such as images/audio/fonts; only allow-listed third-party runtime libraries (`org/spongepowered/**`, `org/objectweb/asm/**`) are permitted.

After the guard passes, `scripts/package.sh` automatically invokes `scripts/make_release_archive.py` (uses only the Python standard library and does not require a system `zip` command) to generate in `release/`:

- `sheep-loader-1.0.0-windows-linux.zip` + `.sha256` (install directory package)
- `sheep-loader-1.0.0-src.zip` + `.sha256` (source package containing source/documentation files in the current workspace not ignored by `.gitignore`)

## 3. API Function Table and CI

```bash
python3 scripts/generate-api-html.py          # regenerate site/sheep-api/index.html and api-contract.json
python3 scripts/generate-api-html.py --check  # only verify the committed site matches current source (run in CI)
```

The site version is read from `API_VERSION` in `sheep-core/.../Adapter.java` (falling back to `LOADER_VERSION`/pom). Generated content has no current timestamp or git commit hash, so it is reproducible; after adding APIs or changing the platform matrix, regenerate and commit the site.

The GitHub Actions workflow is in `.github/workflows/ci.yml`; on JDK 17 it runs `./mvnw -B clean test`, the site `--check`, and release package build verification. `scripts/package.sh` requires `runtime-libs/` to be prepared first (see section 1), then runs the release guard and archive generation.

## 4. Release Process (GitHub Releases)

`release/` is the local packaging output directory, ignored by `.gitignore`, and is not committed to git. Official releases are handled by `.github/workflows/release.yml`:

1. Update the version in `pom.xml` and commit;
2. Create and push a matching tag (e.g. `v1.0.0`), or manually trigger the `Release` workflow with an existing tag;
3. The workflow verifies the tag matches the Maven version, runs tests and site checks, prepares `runtime-libs/`, runs `scripts/package.sh`, verifies `.sha256`, and finally creates/updates the GitHub Release and uploads `sheep-loader-<version>-windows-linux.zip` (with `.sha256`) and the source zip (with `.sha256`).

Do not manually upload archives to the repository or commit `dist/`/`release/` into git anymore.
