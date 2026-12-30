[中文](CONTRIBUTING.md) | [English](CONTRIBUTING.en.md)

# Contributing and Change Requirements

These requirements apply to the code, documentation, scripts, adapters, examples, and release process of the `sheep-loader` project (the main PC repository `sheep-loader` and the mobile repository `sheep-loader-android`).

## 1. Basic Principles

- Small changes (typos, documentation fixes, behavior-preserving local refactoring, additional tests) may be submitted directly as an Issue / Pull Request.
- **Before starting any "substantial change, core change, or roadmap change," you must first notify the maintainer `sheep_mc`, explain the plan, and obtain explicit confirmation.** Do not make the change, merge it, or release it first and notify afterward.
- For urgent security vulnerabilities, a minimal necessary fix may be made first, but the maintainer should be notified as soon as possible afterward and the change description completed.
- Before submitting, ensure that no original game files, copyrighted resources, private keys, or unrelated build artifacts are brought into the repository.

## 2. Cases That Require Advance Notice to `sheep_mc`

### 2.1 Substantial Changes

Including but not limited to:

- Rewriting, splitting, merging, or wholly replacing project modules;
- Batch renaming, moving, or deleting large numbers of files, classes, packages, or public interfaces;
- Replacing the build system, third-party dependencies, runtime libraries, or packaging/release process;
- Changing system-level processes such as installation, upgrades, backups, rollback, self-test, diagnostics, signing, or update checks;
- Large-scale changes to public APIs, the event model, data structures, mod format, or Mixin/rules semantics;
- Changes with a significant impact on performance, compatibility, launch behavior, or user upgrade paths.

### 2.2 Core Changes

Here, "core" refers only to **key code that determines how the loader works as a whole and how Hooks/Mixins are loaded and applied**, not an entire module directory by default. Typical examples include:

- Overall loader logic: Agent startup and bootstrap flow, class loading/classloader handling, mod discovery/resolution/load order and lifecycle, safe mode/launch recovery, and other main flows;
- Core Hook and Mixin pipeline: core Hook registration and dispatch, ASM transformation flow, Mixin bootstrap/service/config registration/application and failure handling, Hook/Mixin injection point mapping;
- Runtime backbone: initialization/lifecycle/event main flows of `SheepRuntime` and `SheepApiRuntime`, and the broad integration between the loader and scripts/rules/overlay layers;
- Cross-version/cross-platform loader core contracts, and core configuration and defaults that determine the behavior of the above flows.

Decision criterion: **Does this change alter "how the loader starts, how mods are loaded, how Hooks/Mixins are applied, or how the runtime main flow proceeds"?**
Fixing a specific feature, a single event/handler, a single adapter detail, an ordinary tool command, or documentation/tests is not a "core change"; however, if the scale or impact is large, still give advance notice under section 2.1 "Substantial Changes."

### 2.3 Roadmap Changes

Including but not limited to:

- Removing, replacing, or weakening Mixin/ASM, runtime bytecode modification, the Hook system, or the script/rule engine;
- Changing the PC version to "API-only / specific-platform-only," or changing the PC version's available capabilities or cross-platform capability boundaries;
- Changing the mod development approach, platform support policy, compatibility commitments, or default behavior;
- Changing the project's positioning, name, package names, repository structure, or branching strategy;
- Changing the license, closed-source authorization policy, contributor agreement, or release/distribution model;
- Starting a separate loader, closed-source derivative, compatibility layer, or fork that may compete with or fragment the official ecosystem.

## 3. Notification Method and Content

Notification channels (choose one; keeping a written record is recommended):

- `@sheep-mc` in a GitHub Issue / Pull Request;
- QQ: `2138896671` (`sheep_mc`);
- Another written channel confirmed by the maintainer.

At minimum, state:

```text
Change type: substantial change / core change / roadmap change
Change description and rationale:
Affected modules/files:
Compatibility impact on PC/Android/API/mod format:
Migration or rollback plan:
Test plan and risks:
Expected timeline:
```

Core/roadmap changes must not be merged without the maintainer's confirmation; the maintainer may require the change to be split, additional compatibility/migration plans or tests to be provided, or may reject changes that conflict with the project's open roadmap. The maintainer may revert, decline to merge, or omit from future releases any unconfirmed core/roadmap changes that were merged without authorization.

## 4. Pull Request Requirements

- Explain what changed, why it changed, and the scope of impact;
- Core changes must include corresponding unit tests or offline verification and must at least pass `mvn test`;
- Changes involving APIs, mod format, Hooks, scripts/rules, or installation/updates must update the relevant documentation and change records at the same time;
- Do not mix unrelated large-scale refactoring into a PR;
- Changes that remove or bypass licenses, attribution, release guards, or security checks will not be accepted without maintainer confirmation.

## 5. Mod Authors and Derivative Projects

- Authors developing ordinary mods using the public `sheep-api`, data formats, rules, or examples do not need to notify `sheep_mc` about ordinary mods.
- For forks, secondary development, or closed-source derivatives based on this project: before changing core code or the technical roadmap, you must also notify `sheep_mc`; closed-source distribution requires prior written authorization under `LICENSE-CLOSED-SOURCE.md`.
- Derivative versions must retain `Based on sheep-loader`, copyright notices, and license notices, must not impersonate official versions or use the licensor's name for endorsement, and must clearly state their unofficial status, technical differences from upstream sheep-loader, and their own feedback channels in their documentation so users do not report derivative issues to the official project.
- Matters related to release, distribution, or closed-source authorization are governed by `LICENSE`, `LICENSE-CLOSED-SOURCE.md` in the repository root, and any separately signed written authorization; this document neither replaces nor expands the rights granted by the licenses.

## 6. Contribution Licensing and Contributor License Agreement (CLA)

- From the effective date of [CLA.en.md](CLA.en.md) (version 1.0, effective 2026-12-28), submitting a Pull Request, patch, Issue attachment, or other contribution to this project constitutes acceptance of that Contributor License Agreement.
- Contributors retain copyright in their contributions but grant `sheep_mc` a worldwide, perpetual, irrevocable, royalty-free, sublicensable, and transferable right to incorporate the contributions into this project and use and distribute them under the dual licenses `GPL-3.0-or-later` and `Sheep Authorized Closed-Source License` (including closed-source authorization and sublicensing to licensees).
- **Contributions submitted before the CLA effective date are not automatically covered retroactively**; using prior contributions in a closed-source licensed version or dual-licensed distribution still requires separate written confirmation from the contributor, and unconfirmed contributions remain under their original license.
- Do not submit contributions if you do not accept the CLA; when submitting on behalf of an employer, school, or other organization, ensure you have the appropriate authorization. The maintainer may require explicit confirmation in a PR (for example, checking the CLA box or replying `I have read and agree to the CLA`).
- If a contributor and `sheep_mc` have signed a separate written agreement, that written agreement prevails.
