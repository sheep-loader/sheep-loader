[中文](PATCH_FORMAT.md) | [English](PATCH_FORMAT.en.md)

# Data Override and Patch Format (0.5.1)

## 1. Whole-File Overrides

Place any file in the mod package using the game root directory structure (both top-level directories and root files are supported):

```text
game/Governments.json
gfx/flags/custom.png
ui/.../something.png
audio/...
map/...
settings/Settings.txt
saves/...
statistics/...
modsExamples/...
selectedProvinces.txt
steam_appid.txt
jre/...
aoh3.exe
```

- Since 0.5.1, except for `sheep-mod/**` and `.sheep/**` used by the loader itself, **all relative file paths** under the game directory can be override targets (including `settings/`, `saves/`, `statistics/`, `mods/`, `modsExamples/`, `jre/`, `aoh3.exe`, and root files such as `selectedProvinces.txt`).
- Forbidden paths: `sheep-mod/**`, `.sheep/**`, absolute paths, drive-letter paths, backslash paths, and non-canonical paths containing `..` or repeated `/`.
- Mod metadata is not treated as override content: in directory mods, root `mod.json`, `lib/`, `patches/`, `lang/`, and directories/files starting with `.`; in JAR mods, `META-INF/`, `lib/`, `*.class`, and `mod.json`. `patches/` and `lang/` continue through their own patch/language channels.
- Root files: directory mods place them directly in the mod root (e.g. `selectedProvinces.txt`); JAR mods place them as entries with the same name at the jar root.
- Symbolic links are ignored and never followed outside the mod directory.
- Whole-file overrides work for both text and binary files; when multiple mods override the same path, the one with the highest load order wins.
- Original files are never modified; binary or in-JAR resources are written to `.sheep/cache/overlay/` when first needed.

## 2. JSON Patch Files

When multiple mods need to modify the same JSON file, use patch files placed under the mod package's `patches/` directory with names ending in `.patch.json`:

```text
patches/game/Governments.json.patch.json
```

Example content:

```json
{
  "target": "game/Governments.json",
  "ops": [
    {
      "op": "set",
      "path": "$.Government[0].Name",
      "value": "Democracy (Sheep Mod)"
    },
    {
      "op": "append",
      "path": "$.Government",
      "value": {
        "Name": "Custom Government",
        "Extra_Tag": "sg",
        "GOV_GROUP_ID": 0
      }
    }
  ]
}
```

Fields:

- `target`: the relative game path to modify; can be any game file except `sheep-mod/**` and `.sheep/**` (including `settings/`, `saves/`, and root files). When omitted, it is inferred from the file's relative path: `patches/<target>.patch.json` → `<target>`, e.g. `patches/selectedProvinces.txt.patch.json` → `selectedProvinces.txt`.
- `ops`: array of operations executed in order; the whole patch file is atomic (if any operation fails, the entire patch does not take effect).
- The config file itself uses lenient JSON; output is strict JSON (quoted keys, no comments, no trailing commas).
- The 0.2.1 lenient parser covers all 4638 `.json` data files in the game, including unquoted keys/strings, single quotes, comments, trailing commas, multi-member objects/arrays omitting commas at line boundaries, `0.1f`/`2.0d` numeric suffixes, and bare string values containing spaces (e.g. `Name: Barclay de Tolly,`).

### Path Syntax

- Starts with `$`.
- Object members: `.Name`, `.Government`; use `["weird key"]` for special characters (single quotes are also accepted, but escaped quotes are not supported).
- Array indices: `[0]` or `.0`.
- Examples: `$`, `$.Government`, `$.Government[0].Name`, `$.Government.0.Name`.

### Operations

| `op` | Semantics |
|---|---|
| `set` | Object member: overwrite if exists, add if not; array index: replace existing element, index must be valid; `$` replaces the entire root document |
| `remove` | Remove an object member or array element; removing the root document is not allowed |
| `merge` | Deep merge: objects merge recursively by key; arrays append to the end of the existing array; other values are replaced directly; `$` merges into the entire root document |
| `append` | Target must be an array; append one element `value` to the end |

`remove` may omit `value`. Patch files with unknown operations or missing `op`/`path` are ignored as a whole at registration time and an error is logged.

## 3. Multi-Mod Merge Order

For each virtual path that is overridden or patched, the merge process is:

1. Start from the original base file (if it exists) as initial content.
2. Traverse mods contributing to that path from low to high load order.
3. For each mod: apply its whole-file override first (if provided), then apply that mod's patch files in registration order.
4. When there are no patches, the highest-priority whole-file override takes effect directly without merging.
5. When patches exist, the result is written to `.sheep/cache/overlay/merged/<target>` and provided to the game as a file handle.
6. If an individual patch file fails, log the source, target, and failed op, and continue with the content before that patch; if there is no base content and no whole-file override, the target does not take effect and an error is logged.

Note: a higher-priority mod's whole-file override **resets** current content, discarding patches and overrides from lower-priority mods for that file; this is intentional and predictable semantics. Use patch files instead of whole-file copies when changes need to stack.

## 4. Read Path and Priority

- `FileManager.loadFile(String)` first asks the loader overlay at entry; on a hit (whole-file override or merged result) it returns the `FileHandle` directly without entering the native `mods/`/Workshop chain.
- Non-`FileManager` loads (images, audio, fonts, direct `Gdx.files` calls) go through `SheepFiles` + `SheepFileHandle`:
  - Reads prefer the overlay, then native `Gdx.files`;
  - `list()`/`child()` and similar merge native directories and virtual directories;
  - `write*`, `delete`, `mkdirs`, `moveTo` continue to target the native location.
- Original `mods/` and Steam Workshop files are never modified; if the same path exists in both a sheep mod and a native mod, the sheep mod takes priority.

## 5. Limitations

- Only JSON/lenient JSON patches are supported; plain text (e.g. `Settings.txt`, `.csv`, root `selectedProvinces.txt`) and binary files (including `aoh3.exe`/files under `jre/`) can only be whole-file overridden.
- The overlay is a read-only virtual layer: game writes to `settings/`, `saves/`, etc. still go to real files in the original game directory; if a file is overridden/patched, subsequent reads still prefer the overlay result and are not written back to the mod package.
- Patches operate on arrays by position/index; if game files are reordered, patches may fail and roll back atomically.
- Patch validation occurs at startup; there is no hot reload.
- Output is compact single-line strict JSON; if a game file uses special syntax unsupported by the parser and parsing fails, the patch falls back to the previous content and logs an error.
- Patch files themselves count as ordinary resources outside the code mod jar conflict check scope; they are not extracted to the game directory.
