[中文](RULES.md) | [English](RULES.en.md)

# Sheep Declarative Rules (JSON, 0.9.6)

You can modify gameplay with JSON rules without writing Java or JavaScript: a rules mod is an ordinary data mod that declares `rules` in `mod.json`; `sheep-api` reuses the event bus and registers listeners before `LoaderReadyEvent`.

See `examples/example-rules-mod/` for a source example (source repository only; release packages do not include example mods).

## 1. mod.json

```json
{
  "schemaVersion": 3,
  "id": "example.my_rules",
  "version": "1.0.0",
  "environment": "pc",
  "depends": {
    "sheeploader": ">=0.9.0, <2.0.0",
    "sheep.api": ">=0.9.0, <2.0.0"
  },
  "custom": {
    "sheep": {
      "rules": ["rules/main.json"]
    }
  }
}
```

- `custom.sheep.rules` is an array of rule files or a single string; paths are relative to the mod root, and absolute paths and `..` are rejected (legacy schema 2 top-level `rules`/`ruleFiles` are no longer supported).
- Rule files, like script files, are not overlay targets; placing them under `rules/` is recommended.
- Rules load in mod load order; an exception in a single rule/action only logs `[rules:<mod>:<file>]` and does not affect other rules or mods.

## 2. Rule File Format

```json
{
  "rules": [
    {
      "id": "reward-player",
      "on": "turnStart",
      "chance": 1.0,
      "cancel": false,
      "when": {
        "turn": { "gte": 10 },
        "civId": [1, 2, 3],
        "decision": { "contains": "recruit" }
      },
      "do": [
        { "action": "log", "message": "turn {event.turn} year {event.year}" },
        { "action": "toast", "message": "Turn {event.turn}: reward!" },
        { "action": "addGold", "civ": "$player", "amount": 100 },
        { "action": "setRelation", "civA": "$event.civA", "civB": "$event.civB", "value": 10 }
      ]
    }
  ]
}
```

Fields:

| Field | Description |
|---|---|
| `id` | Rule name (for logs) |
| `on` | Event name, matching the names in [Script Mod guide](SCRIPTING.en.md) (case-insensitive), e.g. `turnStart`, `warDeclare`, `buildingQueue`, `battleCreated`, `aiDecision`, `peaceTreaty` |
| `when` | Optional event object field conditions; all fields must match. Fields are read via event getters (e.g. `civId()`) or reflection on same-named fields |
| `chance` | Optional 0–1 probability (default 1.0) |
| `cancel` | Optional; when `true`, calls `cancel()` if the event implements `Cancellable` to block the game action (only effective for cancellable events) |
| `do` | Array of actions executed in order (see below) |

### `when` Condition Syntax

- Scalar: equals (numbers compare numerically, booleans compare as case-insensitive strings, others compare as strings).
- Array: the actual value equals any item in the array.
- Object operators: `eq`, `ne`, `gt`, `gte`, `lt`, `lte`, `contains` (string contains or list contains), `in`, `truthy`.
- Examples: `{"turn": {"gte": 10, "lt": 50}}`, `{"decision": "recruit_army"}`, `{"decision": ["recruit_army", "move_units"]}`.

### Value Placeholders

Action arguments support:

- Number/string/boolean constants;
- `$player`: current player civilization id;
- `$event.<getter>`: read from the current event, e.g. `$event.civId`, `$event.provinceId`, `$event.attackerCivId`;
- `{event.<getter>}` in text is substituted (used in `log`/`warn`/`toast` messages).

## 3. Supported Actions

All game actions execute through `SheepApi.actions()` (main thread, return `ActionResult`; failures log a warning):

- Log/UI: `log`, `warn`, `toast` (argument `message`)
- Economy: `addGold` / `setGold` / `addManpower` (`civ`, `amount`)
- Province: `setTaxEfficiency` / `setDevastation` / `setLoot` (`province`, `value`), `addBuildingConstruction` (`province`, `building`, `buildingId`)
- Diplomacy: `declareWar` (`attacker`, `defender`), `makePeace` (`warKey`), `addAlliance`/`removeAlliance`/`addTruce`/`removeTruce`/`addNonAggressionPact`/`addMilitaryAccess`/`addGuarantee` (`civA`, `civB`), `addVassal` (`lord`, `vassal`), `setRelation` (`civA`, `civB`, `value`)
- Technology/loans/war weariness/time: `setActiveResearch` (`civ`, `tech`), `takeLoan` (`civ`), `repayLoan` (`civ`, `index`), `setWarWeariness` (`civ`, `value`), `setGameSpeed` (`value`), `advanceDays` (`days`), `pauseGame`, `resumeGame`

Unknown actions log a warning and are skipped.

## 4. Example: Cancel Player Declaration of War on a Tag

```json
{
  "rules": [
    {
      "id": "no-war-on-zzz",
      "on": "warDeclare",
      "when": { "attackerCivId": "$player" },
      "cancel": true,
      "do": [
        { "action": "toast", "message": "Treaty forbids this war" }
      ]
    }
  ]
}
```

> Limitation: condition value placeholders only support exact field comparisons with `$player` and `$event.*`; for more complex logic use a JavaScript script mod ([Script Mod guide](SCRIPTING.en.md)) or the Java API.

## 5. Debugging and Hot Reload

- `sheep-installer.jar check-mod <rules-mod>` validates `mod.json` and dependencies.
- Startup log prefix `[rules:<modId>:<file>]` shows load counts, errors, and action failures.
- **Reload Scripts** in the in-game Mod Manager (F10) reloads both scripts and rules; `SheepApi.reloadRules()` reloads only rules.
