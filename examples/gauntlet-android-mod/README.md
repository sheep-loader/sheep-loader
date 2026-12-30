[中文](README.md) | [English](README.en.md)

# Sheep Gauntlet Android DEX 探针（0.1.0）

`id: sheep.gauntlet.android`，`schemaVersion: 3`、`environment: "android"`，仅 Android 加载。手机上的代码模组必须是 DEX 包（`mod.json` + `classes.dex`），因此本模块先构建 JVM 包，再用 `sheep-loader-android` 的 `sheep-mobile-patcher.jar pack-mod` 转换。

## 覆盖内容

- 校验 Android 适配器 `aoh3-android-*`、`LoaderContext.readResource`、每模组配置目录隔离/保存/读取/清理；
- 共享 `RuleEngine` 规则加载（`custom.sheep.rules` 声明的 `rules/android_gauntlet.json` 在 `loaderReady`/`gameReady` 记录 `[GAUNTLET][PASS]`）；
- 故意在 `custom.sheep.scripts` 声明 `scripts/unsupported_probe.js`，验证 Android 无 Nashorn 时脚本被跳过/记录错误且模组仍加载不崩溃（`android.scripts.skipped_gracefully`）；
- 事件优先级/可取消事件对象、非法 Action 返回 failure、UI overlay/screen 注册表、`ctx.reloadData()`；
- 隐藏的非模态 UI 探针在首帧 `createActor` 验证默认 CJK 字体与中文/空 Label，追加 `android.ui.widgets` 并重写报告；
- `android.resource.leading_slash` 验证前导 `/` 资源路径被拒绝（0.9.5 已修复，预期 PASS）；
- `negative-fixtures/mixin-rejected/`：Android 上带生效 `mixins`（`environment: "android"`）的负向测试样本，手动复制到手机模组目录可验证解析器拒绝日志（`Mixin configs are not supported on Android (ART); remove "mixins" from mod.json`），不随主模块默认加载。

## 构建 / pack-mod

```bash
# 仓库根目录
./mvnw -pl examples/gauntlet-android-mod -am package -DskipTests

SHEEP_MOBILE_PATCHER=/path/to/sheep-mobile-patcher.jar \
  examples/gauntlet-android-mod/pack-mod.sh
```

`pack-mod.sh` 会执行 `java -Djava.awt.headless=true -Xmx1g -jar "$SHEEP_MOBILE_PATCHER" pack-mod target/sheep-gauntlet-android.jar -o target/sheep-gauntlet-android-dex.jar`，并检查产物含 `classes.dex`、`mod.json`、规则与脚本资源。把 DEX 包放入 `/storage/emulated/0/sheep-mod/` 即可（详细手机安装/权限/日志位置见 [RUNBOOK.md](../gauntlet-mod/RUNBOOK.md) 与 `sheep-loader-android/docs/MOBILE.md`）。

手动测试脚本（Android 不支持）：把 `scripts/unsupported_probe.js` 编译进 DEX 包后不会执行；日志应有跳过/无 Nashorn 的错误提示，`android.scripts.skipped_gracefully` 报告 `PASS supported=no`。

报告路径：`.sheep/config/sheep.gauntlet.android/report.json`（相对公共模组目录）。
