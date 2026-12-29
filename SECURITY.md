# Security Policy

## Supported versions

Security fixes are provided for the latest published release of `Sheep Mod Loader (PC)`
(see [Releases](https://github.com/sheep-loader/sheep-loader/releases)). Older releases may be asked to upgrade before a
fix can be verified.

## Reporting a vulnerability

Please do **not** open a public issue for security vulnerabilities. Use GitHub's
private vulnerability reporting on the **Security** tab of this repository, or
contact the maintainer `@sheep-mc` (QQ: `2138896671`) if private reporting is
unavailable.

Please include:

- affected version, release asset, and platform;
- reproduction steps or a proof of concept;
- impact assessment and any suggested fix.

不要附加游戏二进制、游戏资源、第三方 Mod 私钥或未脱敏的个人路径。

The maintainer will acknowledge the report as soon as possible and coordinate
disclosure after a fix or mitigation is available.

## Scope

In scope: 加载器 Agent、类加载与 Hook/Mixin 管线、Mod 解析/签名/加密 Mod 集成、sheep-api、安装器与更新检查、规则/脚本运行时、发布脚本与文档。

Issues in the game itself, unrelated third-party mods, or user-modified release
archives should be reported to their respective maintainers.
