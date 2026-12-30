[中文](MOD_FORMAT.md) | [English](MOD_FORMAT.en.md)

# Mod Format (0.9.6, schemaVersion 3)

> Since **0.9.5**, `mod.json` uses the Fabric-style **`schemaVersion: 3`**. Legacy `schema: 2` (including top-level `loaderApi`, `game`, and `dependencies` fields) is **no longer compatible**: resolution reports `legacy schema 2 mod.json is no longer supported; migrate to schemaVersion 3` and disables the Mod; the loader does not try to guess or auto-migrate old manifests. See §8 for migration mapping.
>
> The `scripts/` directory is used for JavaScript script mods (see [Script Mod guide](SCRIPTING.en.md)), and `rules/` can be used for declarative JSON rules (see [Declarative rules](RULES.en.md)); like `lib/`, `patches/`, and `lang/`, they do not participate in overlay overrides.

## 1. Package Forms

Among the direct children of `sheep-mod/`, the following two forms are recognized as mods:

1. **Directory mod**: `sheep-mod/<folder>/mod.json`, with resources placed at any relative path under the same directory following the game root structure (e.g. `game/`, `gfx/`, `ui/`, `audio/`, `map/`, `settings/`, `saves/`, `statistics/`, `jre/`, or root files like `selectedProvinces.txt`); `patches/` and `lang/` are reserved patch/language entry points (see [Patch format](PATCH_FORMAT.en.md), [language override format](LANGUAGE_FORMAT.en.md)); code goes in `lib/*.jar`, and nested JARs at other relative paths are declared via `jars`.
2. **JAR mod**: `sheep-mod/<name>.jar` containing `mod.json` at the root; resources follow the game root structure as entries at the jar root; `patches/`, `lang/`, code classes, and Mixin configs are also at the jar root. `META-INF/`, `lib/`, and `*.class` are not treated as overlay content.
3. Only **folders** (containing `mod.json`) and **JAR archives** whose file name ends with `.jar` are recognized; files with extra suffixes such as `xxx.jar.xxx`, `xxx.jar.bak`, `xxx.jar.disabled`, `xxx.jar.old` are not recognized as mods (even if they contain `mod.json`). Directories/files starting with `.` (including `.sheep/`) are ignored; `config.json` is not a mod.
4. Ordinary directories without `mod.json` are ignored; `.jar` files without `mod.json` log a warning and are ignored.
5. `.zip` resource packs are not supported in 0.9.5 (declare nested JARs via the `jars` field, see §3).
6. The installer automatically places `sheep-mod/sheep-api.jar` (id `sheep.api`); it is a normal mod and can be disabled or replaced.

## 2. `mod.json`

```json
{
  "schemaVersion": 3,
  "id": "example.my_mod",
  "version": "1.0.0",
  "name": "My Mod",
  "description": "Example Fabric-style metadata",
  "authors": ["Example Author"],
  "contributors": [],
  "contact": { "homepage": "https://example.com" },
  "license": "MIT",
  "icon": "assets/icon.png",
  "environment": "pc",
  "entrypoints": {
    "main": ["com.example.MyMod"],
    "pc": ["com.example.MyPcEntrypoint"]
  },
  "mixins": [
    { "config": "example.my_mod.mixins.json", "environment": "pc" }
  ],
  "depends": {
    "sheeploader": ">=0.9.0, <2.0.0",
    "sheep.api": ">=0.9.0, <2.0.0"
  },
  "recommends": {},
  "suggests": {},
  "breaks": {},
  "conflicts": {
    "other.mod": ">=1.0.0"
  },
  "provides": ["example.alias"],
  "jars": [],
  "custom": {
    "sheep": {
      "loadAfter": ["other.mod"],
      "priority": 0,
      "rules": ["rules/main.json"],
      "scripts": ["scripts/main.js"],
      "scriptSandbox": false
    }
  }
}
```

| Top-level field | Required | Description |
|---|---|---|
| `$schema` | No | Optional editor schema hint field; ignored by the loader. |
| `schemaVersion` | Yes | Must be the integer `3`; legacy `schema: 2`, `schemaVersion: 99`, non-integers, or strings are rejected. |
| `id` | Yes | `[a-z0-9][a-z0-9_.-]{1,63}`, must not contain `..`, globally unique; reserved id `sheeploader` (virtual loader Mod). Dots are valid and recommended separators (e.g. `sheep.api`, `sheep.crypto`). |
| `version` | Yes | Semantic version (e.g. `1.2.3`, `1.0.0-beta`). |
| `name` | No | Display name; defaults to `id`. |
| `description` | No | Description text. |
| `authors` | No | Array of strings or `{ "name": "...", "contact": {...} }` objects; the display `author` is joined from author names; anti-impersonation relies on signing public key fingerprints. |
| `contributors` | No | Same format as `authors`. |
| `contact` | No | String-to-string map (e.g. `homepage`, `sources`, `issues`). |
| `license` | No | String or string array. |
| `icon` | No | Relative path string, or `{ "64": "assets/icon.png", ... }` (positive integer size to relative path). |
| `environment` | No | Platform filter: `"*"` (default, loads on both PC and Android), `"pc"`, or `"android"`. Platform filtering only; no longer filters by game build version. |
| `entrypoints` | No | Map of keys to entrypoint definitions. Values can be a single class name string, or an array of strings/`{ "value": "class-name", "adapter": "default" }` objects; currently only `adapter: "default"` is supported. At runtime all entrypoint classes run in order: `main` first, then the current platform key (`pc` or `android`); each class must implement `sheep.loader.api.ModInitializer` and have a no-arg constructor. |
| `mixins` | No | String, string array, or array of `{ "config": "file.json", "environment": "*|pc|android" }` objects; Mixin configs must be at the root of the code package. String shorthand is equivalent to `environment: "*"`. PC only registers configs matching the environment (`pc` or `*`); Android rejects the Mod if any Mixin config is active. |
| `depends` | No | Required dependencies: `{ "mod.id": "version range" }`; values may also be arrays of ranges (OR within the array). See §4. |
| `recommends` / `suggests` | No | Optional dependencies with the same syntax as `depends`; only affect ordering and logging (`recommends` version mismatch logs warning, `suggests` logs info); missing target or mismatched version **does not** disable the declarer. |
| `breaks` / `conflicts` | No | Declarative mutual exclusion: `{ "mod.id": "version range" }` or `{ "mod.id": ["range1", "range2"] }`. When the target is enabled and its version matches, the **declarer** is disabled (`breaks` is checked before `conflicts`; both follow the same rules); see §4. |
| `provides` | No | Array of alias ids (e.g. `["example.alias"]`); other Mods can reference aliases in dependency/conflict fields. |
| `jars` | No | Array of nested JARs: `{ "file": "relative/path.jar" }`. PC directory Mods load by relative path; PC JAR Mods are extracted to `sheep-mod/.sheep/cache/nested/<modId>/` and added to class loading. Android explicitly rejects nested JARs (merge with `pack-mod`). See §3. |
| `custom` | No | Third-party/loader custom metadata object; sheep-specific fields all go under `custom.sheep`, see §2.1. |

- Unknown top-level fields log a warning and are ignored (for forward compatibility); invalid types, ids, paths, or version ranges in known fields such as `entrypoints`/`depends` reject **that Mod package** without breaking resolution of other Mods.
- A Mod is considered a "code Mod" and undergoes validation when it has `entrypoints`, `mixins`, directory Mod `lib/*.jar`, or `jars`; pure data jars/directories do not enter the system class loader.
- A jar with only Mixins and no entrypoint classes is also a valid Mod (pure Mixin Mod).
- Mods with Mixins or direct reflection into game-internal classes can no longer use the `game` field to filter builds in the loader; check supported builds yourself in the README or at runtime. The loader's game adapters (`aoh3-win32-*` / `aoh3-android-*`) are only used for Hook selection and bytecode adaptation, not for filtering Mods.

### 2.1 `custom.sheep` Fields

```json
"custom": {
  "sheep": {
    "loadAfter": ["other.mod"],
    "priority": 0,
    "rules": ["rules/main.json"],
    "scripts": ["scripts/main.js"],
    "scriptSandbox": true,
    "embeddedCode": {
      "jar": "lib/helper.jar",
      "dex": "lib/helper.dex",
      "entry": "com.example.Helper",
      "method": "main"
    },
    "encryptedArchive": {
      "archive": "sheep.cipher/payload.zip",
      "format": "sheep-crypt-v1",
      "keyMode": "offline",
      "keyId": "offline-v1",
      "wrappedKey": "<base64>",
      "ephemeralPublicKey": "<base64>",
      "keySalt": "<base64>"
    },
    "rainfall": false
  }
}
```

| `custom.sheep` field | Type | Description |
|---|---|---|
| `loadAfter` | String array | Only affects load order, placing this Mod after those Mods; ignored if the target does not exist or is not enabled. |
| `priority` | Integer | Default `0`; **lower loads earlier**; Kahn sort tie-breaker (first by `priority`, then by id). Non-numbers are rejected. |
| `rules` | String or array | Declarative JSON rule files, relative to the Mod root, rejecting absolute paths and `..`; loaded by `sheep-api`'s `RuleEngine` (see [Declarative rules](RULES.en.md)). |
| `scripts` | String or array | JavaScript script files, relative to the Mod root; loaded by `sheep-api`'s Nashorn runtime (PC only; Android skips and logs; see [Script Mod guide](SCRIPTING.en.md)). If a script listener throws, the script is disabled and removed. |
| `scriptSandbox` | Boolean | When `true`, enables the Nashorn ClassFilter allow-list sandbox for scripts. |
| `embeddedCode` | Object | Explicitly declared on-demand embedded code (PC `.jar` / Android `.dex`), never executed automatically; see §5. |
| `encryptedArchive` | Object | Declares that the entire Mod uses a `sheep-crypt-v1` encrypted archive; requires the `sheep.crypto` Mod; see §6. |
| `rainfall` | Boolean/truthy | 8218 easter egg flag (only effective when the Mod `name` is `8218`). |

Unrecognized keys in `custom` and `custom.sheep` are preserved as-is for tools and do not participate in loading logic.

### Version Range Syntax

- `*` (or `x`): any version; `1.2.3` / `=1.2.3`: exact version.
- `>=1.0.0`, `>1.0`, `<=2.0.0`, `<2.0.0`; **spaces or commas** mean AND (e.g. `>=1.0.0 <2.0.0`, `>=1.0.0, <2.0.0`).
- `||` means OR (e.g. `1.2.x || >=2.0.0`); when the value of `depends`/`breaks`/`conflicts` is an array, array elements are also OR.
- `^0.9.5`: `>=0.9.5` and `<0.10.0`; `^1.2.3`: `>=1.2.3` and `<2.0.0`; `^0.0.3`: `>=0.0.3` and `<0.0.4`.
- `~1.2.3`: `>=1.2.3` and `<1.3.0`; `~1.2` is likewise `>=1.2.0` and `<1.3.0`.
- Wildcards: `1.2.x` = `>=1.2.0 <1.3.0`; `1.x` = `>=1.0.0 <2.0.0`.
- Prerelease suffixes compare per SemVer: `1.0.0-beta < 1.0.0`.
- **API-freeze compatible form**: `^0.9.x` only covers 0.9.x and cannot be used for 1.0.0; to support both 0.9.0+ and 1.0+, write `>=0.9.0, <2.0.0` (same for `depends.sheeploader` and `depends["sheep.api"]`); see [API stability guide](API_STABILITY.en.md).

## 3. Nested JARs (`jars`)

The Fabric-style `jars` field adds extra JARs to the code class loading path:

```json
"jars": [
  { "file": "lib/extra.jar" },
  { "file": "embedded/helper.jar" }
]
```

- **PC directory Mod**: `file` is a path relative to the Mod root, must be inside the Mod directory and end with `.jar`; the JAR is added to the system class loader. Directory Mod `lib/*.jar` files are still auto-discovered; `jars` is for explicitly declaring other paths (and may also declare `lib/*.jar`).
- **PC JAR Mod**: `file` is an entry path at the outer JAR root; the loader extracts it to `sheep-mod/.sheep/cache/nested/<modId>/<sha16>-<name>.jar` and adds it to the class loader (identical content reuses the cache).
- Classes in nested JARs participate alongside the main code package in entrypoint class existence, Mixin config, duplicate class conflict, and forbidden `sheep/loader/**` / `sheep/api/**` bundling checks.
- **Android**: nested JARs are not supported; the resolver reports `nested jars are not supported on Android (ART requires DEX); merge them with pack-mod` and disables the Mod. Merge into a single DEX JAR with `pack-mod` first.
- **Encrypted archive Mods**: the first version does not support nested JARs (`encrypted mods do not support nested jars (sheep-crypt-v1)`).

## 4. Dependencies, Aliases, and Conflict Semantics

### 4.1 Required and Optional Dependencies

- Targets in `depends` must exist, not be disabled, and satisfy at least one range (all AND clauses in a string satisfied, or any one range in an array satisfied); otherwise the Mod is disabled and the reason is logged / recorded in `ModResolution.errors`; other Mods declaring a dependency on the disabled Mod are disabled recursively.
- Virtual Mod: `sheeploader` always exists with the current loader API version (`Adapter.API_VERSION`, currently `0.9.6`). On PC, `sheep.api` comes from the actual `sheep-api.jar`; on **Android**, the built-in API automatically satisfies the `sheep.api` dependency (same version `Adapter.API_VERSION`) without installing `sheep-api.jar`.
- `provides` can expose this Mod under multiple alias ids; references to aliases in dependencies, `recommends`, `suggests`, `breaks`, and `conflicts` resolve to the provider and its version.
- `recommends`/`suggests` only participate in load ordering when the target exists (provider before declarer) and log version mismatch messages; they never disable the declarer.
- Illegal version ranges are rejected during manifest parsing, attributed to that Mod package and disable that Mod, without causing the whole resolution process to throw.

### 4.2 `breaks` / `conflicts`

```json
"conflicts": {
  "other.mod": ">=1.0.0",
  "legacy.mod": "*"
},
"breaks": {
  "alias.mod": ["<1.0.0", ">=2.0.0"]
}
```

- Triggered only when the target Mod is **enabled** and its version matches the range; ignored if the target does not exist, is disabled by `config.json`/safe mode, does not match the platform, or its version is out of range.
- On trigger, the **declarer** is disabled and the reason is logged / recorded in `ModResolution.errors` (e.g. `conflicts with 'other.mod' version 1.2.0 (declared >=1.0.0)` or `breaks with ...`); Mods depending on the disabled party propagate as missing/disabled dependencies.
- Checks use a "snapshot first, then disable uniformly" approach; if both sides declare conflicts against each other, both are disabled, independent of traversal order.
- To keep the declarer, disable the conflicting target in `config.json`'s `disabled`.
- "Conflict" here means declarative mutual exclusion between Mods, not the load-order conflict where multiple Mods override the same game file (the latter is handled by `preflight`/override order).

## 5. Embedded Code (Explicit Declaration, On-Demand Execution)

A Mod may bundle a `.jar` (PC) or `.dex` (Android) as embedded code, but it **must be explicitly declared in `custom.sheep.embeddedCode`**; otherwise the loader neither recognizes nor executes it:

```json
"custom": {
  "sheep": {
    "embeddedCode": {
      "jar": "lib/helper.jar",
      "dex": "lib/helper.dex",
      "entry": "com.example.Helper",
      "method": "main"
    }
  }
}
```

- `jar`: relative path on PC, must end with `.jar`; `dex`: relative path on Android, must end with `.dex`; both can be provided for dual-platform support. Directory Mods resolve relative to the Mod root; JAR Mods resolve as entries at the outer JAR root.
- `entry`: fully qualified class name; required for Android `.dex`; optional on PC, where the embedded JAR's `Main-Class` is used if omitted.
- `method`: static method name, default `main`; supports `public static <any return type> method(String[] args)` or `public static <any return type> method()`, and the return value is returned to the caller.
- The loader only validates the declaration, path, platform, and file header at resolution time; it **never executes automatically**. The Mod calls `ctx.runEmbeddedCode(args...)` when needed in entrypoint code (`ctx.hasEmbeddedCode()` can be checked first).
- Calling the API when `embeddedCode` is not declared throws; declaring only `dex` on PC or only `jar` on Android reports an error at resolution time. A `lib/*.jar` declared as `embeddedCode.jar` in a directory Mod is not automatically added to the system class loading path; it is loaded on demand through the API only.
- **Security note**: embedded code is arbitrary code execution capability and has current process privileges once loaded; only run trusted Mods. The loader does not execute it automatically and does not sandbox its behavior.

## 6. Encrypted Mods (`custom.sheep.encryptedArchive` / `sheep-crypt-v1`)

A Mod can use the `sheep-encrypt` tool to place the entire Mod (code, `game/` resources, `patches/`, `lang/`, `ctx.readResource` resources, etc.) into an encrypted archive, leaving only plaintext `mod.json` and `sheep.cipher/payload.zip` outside:

```json
{
  "schemaVersion": 3,
  "id": "my.encrypted.mod",
  "version": "1.0.0",
  "environment": "*",
  "entrypoints": { "main": ["com.example.MyMod"] },
  "depends": {
    "sheeploader": ">=0.9.0, <2.0.0",
    "sheep.crypto": ">=0.1.0"
  },
  "custom": {
    "sheep": {
      "encryptedArchive": {
        "archive": "sheep.cipher/payload.zip",
        "format": "sheep-crypt-v1",
        "keyMode": "server",
        "keyId": "<random keyId>",
        "serverUrl": "https://keys.example.com",
        "clientToken": "<client verification token>",
        "expectedServerToken": "<expected server auth token>"
      }
    }
  }
}
```

- `keyMode` can be `"offline"` (the decryption Mod uses a built-in offline private key to unwrap `wrappedKey` without network access) or `"server"` (fetch the key from `serverUrl`; optional for studios); offline mode uses the `wrappedKey` / `ephemeralPublicKey` / `keySalt` fields, and both modes share the same `ArchiveCrypto` per-file decryption core.
- The archive is a **ZIP STORE plain archive** (no ZIP built-in encryption); each file is independently encrypted with AES-256-GCM, ZIP entry names are opaque ids, and real paths exist only in the encrypted manifest.
- During resolution the loader first loads the installed `sheep.crypto` decryption Mod, requests token verification from the key server, unwraps each archive's random DEK, and decrypts files one by one; decrypted entries are then used for:
  - Code entrypoint/class validation: PC loads the original `ModInitializer` with an in-memory ClassLoader; Android loads decrypted `classes*.dex` with `InMemoryDexClassLoader`;
  - `OverlayEngine`: overrides, JSON patches, and language merges work the same as normal Mods;
  - `LoaderContext.readResource()`: reads the original Mod's encrypted resources.
- The outer jar contains no plaintext code or resources; decrypted content is not written back to the Mod package. The key server returns `serverToken`, nonce, expiration time, and a DEK wrapped with the client's ephemeral ECDH public key; if token/archive hash/ciphertext verification fails, that Mod is disabled with an error and other normal Mods are unaffected.
- **Limitations**: the first version does not support encrypted Mixin Mods, encrypted nested JARs, encrypted `embeddedCode`, or `android-permissions.json` inside encrypted archives (the tool/resolver reports explicit errors); loading requires access to the key server (first launch on Android waits synchronously, default timeout 15 seconds).
- **Security note**: request tokens are stored in the outer `mod.json` and can be extracted; the server can only verify requests holding the token, not prove the client binary is unmodified. This raises the bar for direct copying/reading of resources, but in-memory decryption can always be debugged/dumped; production servers should use HTTPS.
- Decrypted resources of encrypted Mods are only kept in in-memory overlay handles and are not written as plaintext to `.sheep/cache/overlay`.

## 7. Optional Signature Verification (`<mod>.sheep.sig`)

Detached RSA/SHA-256 signatures generated by `sheep-cli sign-mod <jar|dir> --key <private.key>` are verified automatically during loading:

- Valid signature: the log shows `Mod signature OK [id] author=... key=<public key fingerprint>`, and `ModResolution.signatureFor(id)` can read the result;
- Signature exists but files are tampered/manifest hash mismatches: the Mod is disabled and `signature invalid: ...` is logged;
- Normal Mods without signatures still load normally and are only marked `unsigned`, so third-party development is unaffected; `authors` is for display, and anti-impersonation should rely on public key fingerprints/trusted author configuration.

## 8. Migrating from schema 2

0.9.5 switches hard to `schemaVersion: 3`, and the old format receives an explicit migration error. Field-by-field mapping:

| Old `schema: 2` field | New `schemaVersion: 3` form |
|---|---|
| `"schema": 2` | `"schemaVersion": 3` (required) |
| `"loaderApi": ">=0.9.0, <2.0.0"` | Merge into `"depends": { "sheeploader": ">=0.9.0, <2.0.0" }` |
| `"dependencies": { "mod.id": ">=1.0.0" }` | Merge into `"depends"` (`depends` values may be strings or string arrays) |
| `"game": ["aoh3-win32-*"]` | Use `"environment": "pc"` (or `"*"` / `"android"`); build version restrictions removed and the loader no longer filters by game build |
| `"author": "Name"` | `"authors": ["Name"]` (or `{ "name": "Name", "contact": {...} }`) |
| `"loadAfter": [...]`, `"priority": 0` | Move into `"custom": { "sheep": { "loadAfter": [...], "priority": 0 } }` |
| `"rules": [...]`, `"scripts": [...]`, `"scriptSandbox": true` | Move into `"custom": { "sheep": { "rules": [...], "scripts": [...], "scriptSandbox": true } }` |
| `"embeddedCode": {...}` | Move into `"custom": { "sheep": { "embeddedCode": {...} } }` |
| `"encryptedArchive": {...}` | Move into `"custom": { "sheep": { "encryptedArchive": {...} } }` |
| `"rainfall": true` | Move into `"custom": { "sheep": { "rainfall": true } }` |
| `"entrypoints": { "main": "com.example.MyMod" }` | `"entrypoints": { "main": ["com.example.MyMod"] }` (or an object array `{ "value": "...", "adapter": "default" }`; the single-string shorthand is still parsed by 0.9.5, but arrays are recommended) |
| `"mixins": ["mod.mixins.json"]` | `"mixins": [{ "config": "mod.mixins.json", "environment": "pc" }]` (PC-specific configs should explicitly use `pc`; otherwise strings/`*` count as active on Android and are rejected) |
| `"conflicts": ["other.mod"]` (old array shorthand) | `"conflicts": { "other.mod": "*" }` (`breaks`/`conflicts` only accept object maps) |
| `"recommends"` / `"suggests"` / `"breaks"` / `"provides"` | New top-level fields, syntax in §2/§4 |
| `"jars"` (not in old format) | `"jars": [{ "file": "lib/extra.jar" }]` (PC; Android requires `pack-mod` merging) |

Validate after migration with `check-mod`:

```bash
java -jar sheep-cli.jar check-mod <mod-dir-or-jar> --game-dir <game-dir>
```

## 9. Resolution, Dependencies, and Ordering

1. Scan direct children of `sheep-mod/` and parse `mod.json` (`schemaVersion` must be 3; old schema 2 reports a migration error); invalid manifests only affect the corresponding package.
2. Exclude Mods listed in `config.json`'s `disabled`, or whose `environment` does not match the current platform (platform skips log info, not counted as errors).
3. Prepare nested JARs on PC (directory relative paths / JAR extraction, `lib/*.jar` auto-discovery); on Android, `jars` reports an error and disables that Mod.
4. Check required dependencies (including virtual `sheeploader`, Android built-in `sheep.api`, `provides` aliases); missing/disabled/version mismatch/illegal range disables that Mod and propagates recursively. `recommends`/`suggests` only log and add ordering edges when the target exists.
5. `breaks`/`conflicts` snapshot check: on a match, uniformly disable declarers and re-resolve dependencies.
6. Encrypted archive decryption (requires `sheep.crypto`), optional signature verification.
7. Build the ordering graph: dependency edges (dependent → dependency), `recommends`/`suggests` (provider → declarer), `custom.sheep.loadAfter` (target → declarer), `config.order` (earlier → later); Kahn topological sort with a `(priority, id)` min-heap tie-breaker.
8. Disable all Mods in or blocked by cycles, and re-check dependencies.
9. Code/capability validation:
   - Entrypoint classes exist (`main` + current platform key); Mixin config resources exist at the root of the code jar (active environments only);
   - Bundling `sheep/loader/**` is forbidden; bundling `sheep/api/**` is forbidden except for `sheep.api` itself;
   - Duplicate classes within the same Mod, or class name conflicts with earlier-loaded Mods → disable that Mod and re-sort;
   - `embeddedCode` platform files exist with valid headers; Android permission declarations are well-formed and only allowed for Mods declaring `embeddedCode.dex`;
   - Encrypted Mods do not support Mixin/nested JARs/embeddedCode/android-permissions.
10. Final order `ordered` runs low to high; later means higher priority; overlay files, patches, Mixin registration, and entrypoint initialization all process in this order.

Resolution failures do not block other normal Mods; errors are written to `latest.log` (`Mod '<id>' disabled: <reason>`), and `check-mod` / `doctor` list problems.

## 10. Unified Class Loading and Mixin

- At startup the loader Agent appends every surviving code Mod's jar (including nested JARs) to the **system class loader** (`Instrumentation.appendToSystemClassLoaderSearch`), no longer using separate child class loaders.
- Game classes, `sheep-api` classes, Mod classes, and Mixin classes are visible in the same class loader; methods merged into game classes by Mixins can directly reference the Mod's own helper classes.
- `sponge-mixin-0.15.5.jar` and `asm*-9.6.jar` under `.sheep/lib/` are appended first by the Agent at startup; the loader jar itself contains no Mixin/ASM classes.
- Startup order: resolve/validate Mods → append Mod JARs → `MixinBootstrap.init()` → register all active Mixin configs → advance INIT/DEFAULT → register composite transformer → **register all enabled Mods and their `LoaderContext` first, then run each `ModInitializer.onLoad` in load order** (so when `sheep.api` initializes and loads rules/scripts, it can see all subsequent Mods) → build overlays.
- A Mod may declare multiple entrypoint classes; they run in order: `main`, then platform keys (e.g. `pc`). If an entrypoint class or its `onLoad` throws: log `Mod initializer failed: ...`, remove that Mod and its dependents from the enabled set, and continue loading other Mods.
- Example Mixin config:

```json
{
  "required": true,
  "minVersion": "0.8",
  "package": "com.example.mixin",
  "compatibilityLevel": "JAVA_8",
  "mixins": ["MyGameMixin"],
  "injectors": { "defaultRequire": 1 }
}
```

- Class loading order: loader core hooks (file system wrapper, lifecycle, Steam compatibility) run first, then Mixin transforms the same bytecode.
- Initialization/transformation failure policy:
  - Mixin subsystem startup failure or Mixin transformation exception: log error and abort modded startup (avoid half-applied Mixins);
  - Missing Mixin config reference, missing entrypoint class, duplicate class, dependency issues, invalid manifest: disable the corresponding Mod during resolution; other Mods continue;
  - `ModInitializer` exception: log error and isolate that Mod and its dependents (see above).
- `onLoad(LoaderContext)` is called on the main thread before the game window is created; do not access live game state at that time.

## 11. `config.json`

Path: `sheep-mod/config.json`, optional. If invalid, logs an error and uses an empty default config.

```json
{
  "disabled": ["example.bad_mod"],
  "order": ["sheep.api", "example.data", "example.hello"]
}
```

## 12. Log Keywords

| Log/Error | Meaning |
|---|---|
| `legacy schema 2 mod.json is no longer supported; migrate to schemaVersion 3` | Old-format manifest rejected (wrapped in `invalid mod package`). |
| `Mod '<id>' disabled: ...` | Mod disabled due to resolution/dependency/conflict/code validation errors. |
| `Mod skipped on this platform: ...` | `environment` does not match the current platform. |
| `Mod disabled by config: ...` | Disabled by `config.json`'s `disabled` or an environment variable. |
| `Registered Mixin config ... from ...` | Active Mixin config of a registered Mod. |
| `Mixin subsystem ready` | Mixin service and transformer ready. |
| `Mod initializer finished: ...` | Entrypoint initialization completed. |
| `Mod initializer failed: ...` | Entrypoint initialization failed; that Mod and its dependents are removed for this run. |
| `Mod disabled: dependency '...' failed to initialize` | Cascading disable due to dependency initialization failure. |
| `Mod signature OK [id] ...` / `Mod unsigned [id] ...` | Optional signature verification results. |
| `Decrypted encrypted archive for mod ...` | Encrypted archive decrypted by `sheep.crypto`. |
| `mixin config '...' was not found` | Declared Mixin config not at the root of the code jar. |
| `must not bundle sheep-api classes` | A Mod other than `sheep.api` bundled `sheep/api/**`. |
| `duplicate class ...` | Class name conflict between code Mods (the earlier-loaded one wins). |
| `entrypoint class ... was not found` | Entrypoint class missing. |
| `Mixin configs are not supported on Android (ART); remove "mixins" from mod.json` | Android encountered an active Mixin config. |
| `nested jars are not supported on Android (ART requires DEX); merge them with pack-mod` | Android encountered a `jars` declaration. |
| `cycle` | Circular dependency or blocked by one. |
