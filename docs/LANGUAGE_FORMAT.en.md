[中文](LANGUAGE_FORMAT.md) | [English](LANGUAGE_FORMAT.en.md)

# Language Override Format (0.5.1)

The game reads languages through libGDX `I18NBundle` from `game/languages/Bundle*.properties` (UTF-8 `key = value` text). Version 0.2.1 added **partial language overrides merged by key**, so mods no longer need to copy the entire language file.

## 1. Placement

Create a `lang/` directory in the mod package (directory mods: `<mod>/lang/`; JAR mods: `lang/` at the jar root) and put `.properties` files in it:

```text
<mod>/
├─ mod.json
└─ lang/
   ├─ default.properties          # → game/languages/Bundle.properties (English base bundle)
   ├─ cn_sp.properties            # → game/languages/Bundle_cn_sp.properties
   ├─ de.properties               # → game/languages/Bundle_de.properties
   ├─ civilizations/
   │  ├─ default.properties       # → game/languages/civilizations/Bundle.properties
   │  └─ cn_sp.properties         # → game/languages/civilizations/Bundle_cn_sp.properties
   └─ loading/
      ├─ default.properties       # → game/languages/loading/Bundle.properties
      └─ ja.properties            # → game/languages/loading/Bundle_ja.properties
```

Path mapping rules (relative to `lang/`):

| File under `lang/` | Target virtual path |
|---|---|
| `default.properties`, `en.properties`, `Bundle.properties` | `game/languages/Bundle.properties` |
| `cn_sp.properties` | `game/languages/Bundle_cn_sp.properties` |
| `Bundle_xx.properties` | `game/languages/Bundle_xx.properties` (same file name) |
| `civilizations/<code>.properties` | `game/languages/civilizations/Bundle_<code>.properties` |
| `loading/<code>.properties` | `game/languages/loading/Bundle_<code>.properties` |

- `<code>` may only contain `[A-Za-z0-9_]+`; the three names `default`, `en`, `Bundle` (in any of the above directories) all map to that directory's `Bundle.properties`.
- Only the top level of `lang/` and the `civilizations/` and `loading/` subdirectories are supported; other paths are ignored with a warning.
- `lang/` itself is not exposed to the game root; it is only an override entry point recognized by the loader.
- Existing game language codes can be found in `game/languages/Languages.txt` and `Bundle_*.properties` (e.g. `cn_sp`, `cn_tr`, `de`, `ja`, `ko`, `ru`, `sp`, `ptbr`, etc.).
- To add a brand-new language pack: provide `lang/<new-code>.properties` (a complete bundle is generated directly when no base file exists), and handle the game's language selection list (currently requires overriding `game/languages/Languages.txt` or a future API; merely placing a bundle file will not make it appear in the language selection menu).

## 2. File Format

Standard `.properties` format (same as the game):

```properties
# comment line
NewGame = New Game (Sheep language override)
SheepLangDemo = Language overrides are working!
```

- Use `=` to separate key and value (a key cannot be empty).
- Write Chinese and other characters directly in UTF-8 without `\uXXXX` escapes (`\uXXXX` escape syntax is also preserved as-is).
- Lines starting with `#` or `!` are comments; blank lines are ignored.
- Values may span lines: lines after a key line, before a blank line/comment/next `key =` line, and without `=` are treated as continuation lines of that key (matching the style of the game's own bundles).
- Keys not present in the mod files continue to use the original value.
- Write only entries that need to be changed or added; there is no need to copy the whole original language file.

## 3. Merge Rules

- Order follows mod load order (low → high priority); each mod's `lang/` override is applied to the same target file in sequence.
- For each mod's override:
  - Keys already present in the base file: replace their values (including duplicate keys with the same name in the base file); existing continuation lines for that key are replaced too;
  - Keys not present in the base file: append to the end of the file (with a `# Language overrides (Sheep loader)` group comment);
  - A higher-priority mod overrides changes to the same key by lower-priority mods; changes to different keys stack.
- Unmodified original lines, comments, blank lines, and line-ending style (CRLF/LF) are preserved.
- `lang/` overrides share the same merge pipeline as whole-file overrides/JSON patches and are applied in mod order; direct whole-file overrides of `game/languages/Bundle_*.properties` still work (they replace the entire file and do not merge the base language).
- At each startup, merged results are generated on demand under `sheep-mod/.sheep/cache/overlay/merged/game/languages/...`; original language files are not modified.
- This is a **data override** and requires no Mixin/code; pure data mods can use it directly.

## 4. Example

The source repository example module `examples/example-data-mod` (not included in release packages; build it yourself) contains:

- `lang/default.properties`: overrides `NewGame`, adds `SheepLangDemo`
- `lang/cn_sp.properties`: contains Chinese versions overriding `NewGame` and adding `SheepLangDemo`

Build it, manually place it in `sheep-mod/`, and launch the game: the "New Game" button text in the English/Simplified Chinese menus should show the localized versions marked as Sheep language overrides, and the log should contain:

```text
Registered language overlay from sheep.example.data: example-data-mod.jar!lang/default.properties -> game/languages/Bundle.properties
Registered language overlay from sheep.example.data: example-data-mod.jar!lang/cn_sp.properties -> game/languages/Bundle_cn_sp.properties
```

## 5. Relationship with the Game Loading Flow

- `LanguageManager` reads the merged bundle in its constructor through `FileManager.loadFile("game/languages/Bundle...")`; the overlay Hook in `FileManager.loadFile` returns the merged result.
- Sub-bundles (`game/languages/civilizations/Bundle*`, `game/languages/loading/Bundle*`) use the same mechanism.
- `game/languages/Languages.txt` is not `.properties`; modify it with an ordinary whole-file override (or a future text patch).
- `settings/` is not modified; the game's currently selected language is still determined by the native settings.
