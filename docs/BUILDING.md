# 构建与源码说明（0.9.3）

## 1. 构建与打包

```bash
cd sheep-loader
mvn test                         # 单元测试
bash scripts/package.sh          # mvn package + 组装 dist/sheep-loader-0.9.3 + 发布守卫
```

模块：

| 模块 | 作用 |
|---|---|
| `sheep-loader` | Agent、Mixin 集成、核心 Hook、覆盖层、mod 解析、适配器资源 |
| `sheep-api` | API mod（事件/访问器/UI/Mixins） |
| `sheep-installer` | 安装/体检/卸载 + 启动脚本模板 |
| `examples/example-code-mod` | 依赖 sheep-api 的 API 示例（仅源码仓库，不随发布包分发） |
| `examples/example-mixin-mod` | 纯 Mixin 示例（仅源码仓库，不随发布包分发） |
| `examples/example-data-mod` | 数据补丁示例（仅源码仓库，不随发布包分发） |
| `runtime-libs/` | 打包进 `payload/lib/` 的 Mixin/ASM 运行库 |
| `adapters/` | 版本适配器 JSON |

第三方声明见 [THIRD_PARTY.md](THIRD_PARTY.md)。

---


## 2. 获取 `runtime-libs/`（不随源码仓库提交）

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
mvn -q dependency:get -Dartifact=net.fabricmc:sponge-mixin:0.15.5+mixin.0.8.7
cp "$HOME/.m2/repository/net/fabricmc/sponge-mixin/0.15.5+mixin.0.8.7/sponge-mixin-0.15.5+mixin.0.8.7.jar" \
   runtime-libs/sponge-mixin-0.15.5.jar
for a in asm asm-tree asm-commons asm-util asm-analysis; do
  mvn -q dependency:get -Dartifact=org.ow2.asm:$a:9.6
  cp "$HOME/.m2/repository/org/ow2/asm/$a/9.6/$a-9.6.jar" runtime-libs/
done
```

也可以直接从本机已有的 0.9.3 发布包 `payload/lib/` 复制这 6 个 jar 到 `runtime-libs/`。详细依赖与许可证见 [THIRD_PARTY.md](THIRD_PARTY.md)。


## 3. 发布包校验

发布守卫 `scripts/verify-release.py` 会检查所有文件/apk/jar：拒绝游戏目录、`aoc/**`/`com/badlogic/**` 游戏类、图片/音频/字体等游戏资产；只允许白名单内的第三方运行库（`org/spongepowered/**`、`org/objectweb/asm/**`）。
