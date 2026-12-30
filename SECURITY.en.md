[中文](SECURITY.md) | [English](SECURITY.en.md)

# Security Policy

## Supported Versions

Security fixes are provided only for the latest published release of `Sheep Mod Loader (PC)` (see [Releases](https://github.com/sheep-loader/sheep-loader/releases)). Older releases may be asked to upgrade before a fix can be verified.

## Reporting a Vulnerability

Please **do not** open a public issue for security vulnerabilities. Use GitHub's private vulnerability reporting on the **Security** tab of this repository, or contact the maintainer `@sheep-mc` (QQ: `2138896671`) if private reporting is unavailable.

Please include:

- the affected version, release asset, and platform;
- reproduction steps or a proof of concept;
- an impact assessment and any suggested fix.

Do not attach game binaries, game resources, private keys from third-party mods, or unsanitized personal paths.

The maintainer will acknowledge the report as soon as possible and coordinate disclosure once a fix or mitigation is available.

## Scope

In scope: the loader Agent, class loading and the Hook/Mixin pipeline, mod resolution/signing/encrypted-mod integration, sheep-api, the installer and update checks, the rules/script runtime, release scripts, and documentation.

Issues in the game itself, unrelated third-party mods, or user-modified release archives should be reported to their respective maintainers.
