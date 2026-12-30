[中文](API_STABILITY.md) | [English](API_STABILITY.en.md)

# API Stability and Mod Compatibility Guide (0.9.6 / 1.0)

## 1. API Freeze Declaration

Starting with **0.9.3**, the public Java Mod API of `sheep-loader` is **frozen**:

- Documented public classes, methods, events, actions, UI, config, resource, and localization interfaces in `sheep.api.*`;
- The Mod entry contract in `sheep.loader.api.*` (`ModInitializer`, `LoaderContext`, `ModInfo`, `LoaderInfo`, `SheepLogger`);
- Documented rules (`rules`), the script facade (`Sheep`), data/language overrides, and config directory conventions.

**Rules going forward:**

1. **1.0.0 contains no breaking Java API changes**; interfaces published and documented since 0.9.0 remain compatible, and only backward-compatible additions are allowed.
2. Incompatible public Java API changes may only happen in the next major version (**2.0.0** and later).
3. If an interface must be deprecated, it will first be marked as deprecated in the docs/CHANGELOG and kept at least until the next major version.
4. The following are **not part of the API freeze**: internal implementation classes such as `sheep.api.core.SheepApiRuntime` and `ui.impl.*`, reflection into game-internal classes/fields, adapter internal formats, and platform-private implementations. Mods that depend on them (including Mixin directly injecting into game classes) are still affected by game versions, but are no longer filtered by the loader through the `mod.json` `game` field (adapters are only used for Hook selection/bytecode adaptation).
5. Android shares the same frozen API contract, but platform capabilities remain governed by [platform capability matrix](PLATFORMS.en.md); the frozen API does not bring PC-only Mixin/script capabilities to mobile.
6. Backward-compatible additions (without changing existing signatures) may be added to the frozen API; for example, `LoaderContext.hasEmbeddedCode()/runEmbeddedCode(...)` is an explicit opt-in addition. Mods using new APIs should set the minimum `depends.sheeploader` to the version that actually includes that API (e.g. `>=1.0.0, <2.0.0`), and should not claim compatibility with older loaders that lack the new API.

> **0.9.5 format change note**: `mod.json` switched hard from `schema: 2` to the Fabric-style `schemaVersion: 3`, without changing frozen Java API signatures. Legacy schema 2 manifests are explicitly rejected with a migration message and are no longer supported; see [Mod format](MOD_FORMAT.en.md) for the new format fields. This is a breaking manifest format change before 1.0, so the loader version moved to **0.9.5** separately.
>
> **0.9.6 extension note**: method-level hooks, native object access, save sidecar data, UI input/map camera, scenario editor, and UFMS reservation were added as **new APIs** without changing the signatures frozen in 0.9.5. Mods using these APIs should raise the minimum `depends.sheep.api` to `>=0.9.6, <2.0.0` (same for the built-in Android API); Mods using only older APIs may continue to use `>=0.9.0, <2.0.0`.

## 2. Recommended Usage: Compatible with Both 0.9.0 and 1.0+

`mod.json` uses `schemaVersion: 3`. **Do not write `^0.9.x` for `sheep.api` / `sheeploader`**: under SemVer, `^0.9.5` = `>=0.9.5, <0.10.0`, which only covers 0.9.x, so **1.0.0 will be rejected for violating the `<0.10.0` upper bound**.

### 2.1 Recommended: Declare a Range Covering 0.9.0–1.x

For a new Mod that only uses APIs available in 0.9.0:

```json
{
  "schemaVersion": 3,
  "id": "example.my_mod",
  "name": "My Mod",
  "version": "1.0.0",
  "environment": "pc",
  "entrypoints": {
    "main": ["com.example.MyMod"]
  },
  "depends": {
    "sheeploader": ">=0.9.0, <2.0.0",
    "sheep.api": ">=0.9.0, <2.0.0"
  }
}
```

- Using `>=0.9.0, <2.0.0` for `depends.sheeploader` means **0.9.0 and future 1.x versions (including 1.0.0) can load it** (0.9.0–0.9.4 use the old schema 2, so the manifest format itself differs; use the matching format for that version).
- Mods using `sheep-api` must also set `depends["sheep.api"]` to the same compatible range; **do not keep `^0.9.x`**. On Android, the built-in `sheep.api` automatically satisfies this dependency with the current API version.
- If the Mod uses an API or behavior added/fixed in 0.9.5, raise the lower bound to the actual minimum version, e.g. `>=0.9.5, <2.0.0`; do not falsely claim compatibility with 0.9.0.
- Mods that only do data/language overrides and do not use `sheep-api` may omit the `sheep.api` dependency, but should still declare an explicit range for `sheeploader`.
- If you explicitly accept the compatibility risk of all future versions (including 2.x), you may write `>=0.9.0`; generally it is recommended to include `<2.0.0` to leave room for a future major version.

### 2.2 Migration Guide for Old Mods

0.9.5 also upgraded the `mod.json` format; old schema 2 Mods must migrate according to [Mod format](MOD_FORMAT.en.md) §8. Common version range conversions:

| Old form (schema 2) | New form (schemaVersion 3) | Notes |
|---|---|---|
| `"schema": 2` | `"schemaVersion": 3` | Hard switch; old format is rejected with a migration hint |
| `"loaderApi": "^0.9.0"` | `"depends": { "sheeploader": ">=0.9.0, <2.0.0" }` | Pure 0.9.0 baseline API |
| `"loaderApi": "^0.9.3"` | `"depends": { "sheeploader": ">=0.9.3, <2.0.0" }` (or lower bound 0.9.0 if 0.9.3 features are truly unused) | Avoid the `<0.10.0` upper bound |
| `"dependencies": { "sheep.api": "^0.9.3" }` | `"depends": { "sheep.api": ">=0.9.0, <2.0.0" }` | Built-in `sheep.api` in 1.0.0 also satisfies this range |
| `"loaderApi": "*"` | `"depends": { "sheeploader": "*" }` (prefer an explicit range) | Explicitly declare compatibility boundaries |
| `"game": ["aoh3-win32-*"]` | `"environment": "pc"` (or `"*"` / `"android"`) | No longer filters by game build; check Mixin/reflection compatibility yourself |

Validate after migration with `check-mod`:

```bash
java -jar sheep-cli.jar check-mod <mod-dir-or-jar> --game-dir <game-dir>
```

### 2.3 Boundaries to Keep in Mind

- `depends.sheeploader` only controls loader API compatibility; Mods with **Mixins/reflection that directly depend on game-internal classes** can no longer restrict the game build in the manifest (the `game` field was removed). They should check compatibility themselves in the README or at runtime, and ensure Mixin targets match the current game version. API freeze does not mean game-internal signatures are frozen.
- If rules/scripts/UI use PC-only capabilities unsupported on Android (Mixin, Nashorn scripts, etc.), they remain governed by the platform capability matrix; `environment` only filters PC/Android platforms.
- Version ranges in `depends` / `breaks` / `conflicts` are parsed by Fabric-style SemVer rules (space/comma for AND, `||` for OR, arrays for OR); this specification relies on no implicit compatibility special cases—the range written by the author is exactly the range validated.
