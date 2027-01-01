[中文](BUILDING.md) | [English](BUILDING.en.md)

# 构建与源码说明（1.0.0）

## 0. 前置条件

- **JDK**：推荐 **JDK 17 LTS**（CI 使用 Temurin 17）；项目字节码目标为 Java 8（`maven.compiler.release=8`），更新的 JDK 通常也可构建。
- **Maven**：使用仓库自带的 Maven Wrapper（`./mvnw`，Maven 3.9.11），无需系统预装 Maven。
- **Python 3**：用于发布守卫、发布包 zip/校验文件生成和 API 函数表生成。
- 不需要预装游戏文件或游戏类即可执行 `./mvnw clean test`。`sheep-api` 与 Mixin 示例通过 Maven Compiler 的 `<proc>none</proc>` 关闭了 Sponge Mixin 注解处理器（该处理器会自动发现并要求目标游戏类，仅用于混淆映射）；运行时 Mixin 不受影响，目标/契约校验由可选的离线 fixture 测试负责。

```bash
cd sheep-loader
./mvnw clean test                # 干净构建 + 全部单元测试（不依赖游戏文件）
bash scripts/package.sh          # mvn package + 组装 release/sheep-loader-1.0.0 + 发布守卫 + 生成 zip/校验文件
```

### 离线游戏 fixture 测试（可选）

`HookTransformerTest`、`AdapterGeneratorTest` 与 `GameContractTest` 在默认路径存在游戏构建时会自动执行；否则 JUnit 会标记为跳过。其他环境可用环境变量 `SHEEP_TEST_GAME_FIXTURES` 或系统属性 `-Dsheep.test.game.fixtures=<路径1>:<路径2>`（Windows 用 `;`，也支持逗号分隔）指定合法持有的 `aoh3.exe` / `game.jar`。若显式设置了该变量但没有任何可读文件，测试会失败而不是静默跳过。**不要将游戏文件提交到仓库。**

`./mvnw test` 中的 fixture 测试默认在 CI 中会显示跳过；CI 仍会执行所有不依赖游戏文件的单元测试。可用 `./mvnw -Dsheep.test.game.fixtures=... test` 在具备合法游戏的私有环境中运行完整离线契约测试。

模块：

| 模块 | 作用 |
|---|---|
| `sheep-loader` | Agent、Mixin 集成、核心 Hook、覆盖层、mod 解析、适配器资源 |
| `sheep-api` | API mod（事件/访问器/UI/Mixins） |
| `sheep-installer` | 安装/体检/卸载 + 启动脚本模板 |
| `examples/example-code-mod` | 依赖 sheep-api 的 API 示例（仅源码仓库，不随发布包分发） |
| `examples/example-mixin-mod` | 纯 Mixin 示例（仅源码仓库，不随发布包分发） |
| `examples/example-data-mod` | 数据补丁示例（仅源码仓库，不随发布包分发） |
| `examples/gauntlet-mod` | `sheep.gauntlet` 雷区测试 Mod（PC/Android 共享探针 + 规则/脚本/数据；仅源码仓库） |
| `examples/gauntlet-mixin-mod` | `sheep.gauntlet.mixin` PC 专属 Mixin 注解/注入点探针（仅源码仓库） |
| `examples/gauntlet-android-mod` | `sheep.gauntlet.android` Android DEX 探针（需 `sheep-loader-android` 的 `pack-mod`；仅源码仓库） |
| `runtime-libs/` | 打包进 `payload/lib/` 的 Mixin/ASM 运行库 |
| `adapters/` | 版本适配器 JSON |

第三方声明见 [第三方声明](THIRD_PARTY.md)。

---

## 1. 获取 `runtime-libs/`（不随源码仓库提交）

`runtime-libs/` 中是第三方 Mixin/ASM jar，受各自许可证约束，不纳入源码仓库。运行 `scripts/package.sh` 前需先放入以下 6 个文件：

```text
runtime-libs/
├─ sponge-mixin-0.15.5.jar      # net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
├─ asm-9.6.jar                  # org.ow2.asm:asm:9.6
├─ asm-tree-9.6.jar
├─ asm-commons-9.6.jar
├─ asm-util-9.6.jar
└─ asm-analysis-9.6.jar
```

获取方式（需要可访问 Maven Central 与 FabricMC Maven）：

```bash
cd sheep-loader-repo   # 仓库根目录
mkdir -p runtime-libs
./mvnw -q dependency:get -Dartifact=net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
cp "$HOME/.m2/repository/net/fabricmc/sponge-mixin/0.15.5+mixin.0.8.7/sponge-mixin-0.15.5+mixin.0.8.7.jar" \
   runtime-libs/sponge-mixin-0.15.5.jar
for a in asm asm-tree asm-commons asm-util asm-analysis; do
  ./mvnw -q dependency:get -Dartifact=org.ow2.asm:$a:9.6
  cp "$HOME/.m2/repository/org/ow2/asm/$a/9.6/$a-9.6.jar" runtime-libs/
done
```

也可以直接从本机已有的 1.0.0 发布包 `payload/lib/` 复制这 6 个 jar 到 `runtime-libs/`。详细依赖与许可证见 [第三方声明](THIRD_PARTY.md)。

## 2. 发布包校验与归档

发布守卫 `scripts/verify-release.py` 会检查所有文件/apk/jar：拒绝游戏目录、`aoc/**`/`com/badlogic/**` 游戏类、图片/音频/字体等游戏资产；只允许白名单内的第三方运行库（`org/spongepowered/**`、`org/objectweb/asm/**`）。

`scripts/package.sh` 在守卫通过后会自动调用 `scripts/make_release_archive.py`（仅依赖 Python 标准库，不要求系统安装 `zip` 命令），在 `release/` 生成：

- `sheep-loader-1.0.0-windows-linux.zip` + `.sha256`（安装目录包）
- `sheep-loader-1.0.0-src.zip` + `.sha256`（源码包，包含当前工作区中未被 `.gitignore` 忽略的源码/文档文件）

## 3. API 函数表与 CI

```bash
python3 scripts/generate-api-html.py          # 重新生成 site/sheep-api/index.html 与 api-contract.json
python3 scripts/generate-api-html.py --check  # 只校验已提交站点是否与当前源码一致（CI 会运行）
```

站点版本号从 `sheep-core/.../Adapter.java` 的 `API_VERSION`（回退 `LOADER_VERSION`/pom）读取，生成内容不包含当前时间或 git 提交号，因此可复现；新增 API/修改平台矩阵后请重新生成并提交站点。

GitHub Actions 工作流位于 `.github/workflows/ci.yml`，在 JDK 17 上运行 `./mvnw -B clean test`、站点 `--check` 以及发布包构建验证。`scripts/package.sh` 需要先准备 `runtime-libs/`（见第 1 节），再运行发布守卫和归档。

## 4. 发布流程（GitHub Releases）

`release/` 是本地打包输出目录，已被 `.gitignore` 忽略，不提交到 git。正式发布由 `.github/workflows/release.yml` 负责：

1. 更新 `pom.xml` 版本并提交；
2. 创建并推送匹配的标签（如 `v1.0.0`），或手动触发 `Release` 工作流并填写已有 tag；
3. 工作流会校验 tag 与 Maven 版本一致、运行测试与站点检查、准备 `runtime-libs/`、执行 `scripts/package.sh`、校验 `.sha256`，最后创建/更新 GitHub Release 并上传 `sheep-loader-<version>-windows-linux.zip`（含 `.sha256`）与源码 zip（含 `.sha256`）。

不再手工把归档上传到仓库或把 `dist/`/`release/` 提交进 git。
