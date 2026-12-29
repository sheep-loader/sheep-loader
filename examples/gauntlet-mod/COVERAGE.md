# Sheep Gauntlet 覆盖矩阵（sheep.gauntlet 0.1.0）

> 依据：仓库 `README.md`、`docs/MOD_FORMAT.md`、`docs/API.md`、`docs/API_COOKBOOK.md`、`docs/RULES.md`、`docs/SCRIPTING.md`、`docs/ARCHITECTURE.md`、`docs/PLATFORMS.md`、`docs/PATCH_FORMAT.md`、`docs/LANGUAGE_FORMAT.md`，以及 `sheep-core` / `sheep-api` / `sheep-loader` 源码与现有测试。
> 约定：`PASS` = 符合文档/安全预期；`WARN` = 未文档化的兼容行为、当前平台 N/A 或已知限制；`FAIL` = 与文档契约冲突或可能暴露加载器缺陷（测试 Mod 自身不会让游戏崩溃，只会记录到日志和 `report.json`）。
> `supported` 列：`yes` = 当前加载器支持；`partial` = 仅部分平台/部分能力支持；`na` = 当前版本/平台明确不支持（N/A）。

## 0. 模块拆分

| 模块 | 平台 | 作用 | N/A 说明 |
|---|---|---|---|
| `examples/gauntlet-mod`（id `sheep.gauntlet`） | PC + Android（Android 需 `pack-mod` 转 DEX） | 共享数据/补丁/语言/规则 + 安全 API 运行时探针 + 报告 | — |
| `examples/gauntlet-mixin-mod`（id `sheep.gauntlet.mixin`） | **仅 PC**（`game: ["aoh3-win32-*"]`） | Mixin/ASM 注解、注入点、可选兼容探针 | Android 不支持 Mixin/ASM（ART 无运行时类转换），该模块不进入 Android；Android 端由解析器拒绝并给出原因 |
| `examples/gauntlet-android-mod`（id `sheep.gauntlet.android`） | **仅 Android**（`game: ["aoh3-android-*"]`） | Android DEX 代码 Mod 探针（`pack-mod` 转换后运行），验证共享 API、规则、配置、UI 注册表以及 `scripts` 在 Android 被跳过 | PC 不匹配 `game`，不会加载 |

## 1. manifest / 依赖 / 排序

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| SemVer `^` 边界 | `manifest.semver.caret` | `^0.9.3` 接受 0.9.3/0.9.114514，拒绝 0.10.1/1.0.0；`^1.2.3` 拒绝 2.0.0 | yes（`SemVer.java`、`API_STABILITY.md`） |
| SemVer `~` 边界 | `manifest.semver.tilde` | `~1.2.3` 接受 1.2.9，拒绝 1.3.0 | yes |
| 预发布版本 | `manifest.semver.prerelease` | `1.0.0-beta < 1.0.0`，按字典序比较 | yes（`MOD_FORMAT.md` §版本范围语法） |
| 上下限 AND 组合 | `manifest.semver.and_bounds` | `>=1.0.0, <2.0.0` 接受 1.9.9，拒绝 2.0.0 与 0.9.9 | yes |
| 非法版本范围 | `manifest.semver.invalid_range` | 非法 `loaderApi`/依赖范围应使该 Mod 被禁用并记录 error，而不是让解析过程抛出未捕获异常 | yes（若抛异常则 FAIL；当前源码 `SemVer.satisfies` 不捕获非法 requirement，为疑似加载器缺陷） |
| 依赖顺序/priority/loadAfter | `manifest.resolve.order` | 依赖在声明方之前，`loadAfter` 生效，`priority` 数值小先加载，平局按 id | yes（`ModResolver.java`） |
| 重复 mod id | `manifest.resolve.duplicate_id` | 重复 id 报错，先发现者保留，另一份禁用 | yes（`ModResolverTest`） |
| 缺失依赖/循环/冲突 | `manifest.resolve.missing_cycle_conflict` | 缺失依赖、依赖环与被环阻塞者、声明式冲突均记录 error 并禁用相关方 | yes |
| 缺失/未知字段 | `manifest.manifest.unknown_missing_fields` | 未知字段忽略；缺失 id/version、非法 id、priority 非数字被拒绝；`schema` 仅保留 | yes（`ModManifest.java`） |
| 重复 JSON 键 | `manifest.manifest.duplicate_json_keys` | 记录“后值覆盖前值”的当前行为（文档未规定，标 WARN） | partial（`Json.java` LinkedHashMap.put 静默覆盖） |
| 目录 Mod vs JAR Mod | `manifest.package.dir_jar_rules` | 目录 `mod.json` 与 jar 根部 `mod.json` 均可发现；无 `mod.json` 的 jar 忽略并 warning；`.jar.bak/.jar.disabled` 忽略；`.JAR` 大小写按实现接受 | yes（`MOD_FORMAT.md` §1） |
| 资源文件名大小写/空格/中文/空文件 | `manifest.resource_names_empty` | overlay 能索引并解析 `CaseProbe.txt`、`with space.txt`、`中文.txt`、0 字节文件；路径保持相对规范 | yes（`OverlayEngine` 任意相对路径；大小写取决于底层文件系统） |

## 2. Overlay / JSON 补丁 / 语言

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| 整文件覆盖优先级 | `overlay.full_file.winner` | 加载顺序高者整文件覆盖生效 | yes |
| JSON `set/merge/remove/append` | `overlay.patch.ops_set_merge_remove_append` | 对象/数组路径、`$` 根部、点号/方括号/`.0` 下标均符合 `PATCH_FORMAT.md` | yes |
| 缺失路径 | `overlay.patch.missing_path_atomic` | 补丁任一 op 失败时整份补丁回退，保留上一份内容 | yes（Overlay 层原子回退；`JsonPatchEngine` 直接调用会修改传入对象，见疑似 bug） |
| 类型不匹配 | `overlay.patch.type_mismatch` | 对非数组 append、对非对象 set 子成员等失败并回退 | yes |
| `null` 与根部替换 | `overlay.patch.null_root` | `set $.x = null` 写出 JSON `null`；`set $` 替换根文档；`remove $` 拒绝 | yes |
| 数组边界 | `overlay.patch.array_bounds` | 越界 set/remove/append 失败并回退；负下标路径被语法拒绝 | yes |
| 重复键（JSON） | `overlay.patch.duplicate_keys` | 当前解析器后值覆盖前值（文档未规定，标 WARN） | partial |
| CRLF / BOM / UTF-8 / GBK | `overlay.patch.encodings_utf8_bom_crlf`、`overlay.patch.gbk` | UTF-8、BOM、CRLF 正常；GBK 非 UTF-8，按文档只支持 UTF-8，标 WARN/N/A | yes（UTF-8）/ na（GBK，文档要求 UTF-8） |
| 未知 op / 缺 op/path | `overlay.patch.unknown_op` | 缺 op/path 注册阶段整份忽略；未知 op 不生效并记录 error（当前实现延迟到 resolve 阶段报错，记录 WARN 说明） | yes（结果等价，时序差异标 WARN） |
| 同一目标多次覆盖 | `overlay.same_target.multi_override` | 按加载顺序全文件→补丁合成；高优先级全文件重置低优先级结果（文档语义） | yes |
| `reloadData` 后一致性 | `overlay.reload.consistency` | 重建 OverlayEngine 后同一输入解析结果一致；修改磁盘资源后重建可读到新值；缓存被清理 | yes（JUnit/沙箱 + 运行时延迟复验） |
| lang 缺 key / 重复 key / 转义 | `overlay.lang.merge_missing_duplicate_escape` | 未出现 key 保留原值；新 key 追加到分组注释后；基础重复 key 全部替换；`\uXXXX` 原样保留；续行保留 | yes（`LanguageProperties`） |
| lang CRLF / BOM | `overlay.lang.crlf_bom` | 保留基础 CRLF 风格；override BOM 被剥离；注释/空行保留 | yes |
| 路径安全 | `overlay.path.safety` | 拒绝 `..`、绝对路径、盘符、反斜杠、重复 `/`、`sheep-mod/**`、`.sheep/**`；请求路径规范化 | yes（`OverlayEngineTest`） |

## 3. 资源与配置

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| `readResource` 正常/二进制 | `resource.read.normal_types` | 读取文本、中文/空格/大小写路径、二进制字节完全一致、空文件返回 0 字节 | yes |
| 前导斜杠 | `resource.read.leading_slash` | API 文档称拒绝绝对路径；当前实现会剥离 `/` 后读取，若接受则标 FAIL 并以日志/报告记录 | 预期 yes，实际行为见报告（疑似 bug） |
| `../` 路径穿越 | `resource.read.traversal` | 抛出 `IllegalArgumentException`，不读取资源 | yes |
| 反斜杠 | `resource.read.backslash` | 规范化为 `/` 后读取（安全但不属文档承诺，标 WARN 记录当前行为） | partial |
| 不存在路径 | `resource.read.missing` | 返回 `null`；`hasResource` 返回 `false` | yes |
| `hasResource` 镜像 | `resource.has.mirror` | 正常/不存在/穿越路径不崩溃；穿越路径显式拒绝（抛出或 false） | yes |
| 每 Mod 配置隔离 | `config.isolation` | `configDir()` 与 `SheepApi.configDir(id)` 隔离；非法 modId（`/`、`\`、`..`）被拒绝 | yes |
| `config(modId, fileName)` 文件名穿越 | `config.filename_traversal` | 文件名不应逃逸本 Mod 配置目录；若解析到配置目录外（不写入）标 FAIL | 预期 yes，实际见报告（疑似 bug） |
| 损坏 JSON | `config.corrupt_json` | `ModConfig.load` 不崩溃，使用默认值（记录 WARN：无诊断日志） | partial（源码注释说明回退；API 文档未写） |
| 保存失败 | `config.save_failure` | `save()` 抛 `IllegalStateException`，`trySave()` 返回 `false` | yes（`API.md` §4） |
| 重载往返 | `config.reload_roundtrip` | `set/save` 后重新 load 读回 string/int/long/double/boolean | yes |
| 无权限路径 | `config.unwritable_path` | 目标不可写时 `trySave=false` 且 `save()` 抛异常，不破坏配置 | yes（无法构造只读场景时 WARN/N/A） |
| 超长路径 | `config.overlong_path` | 超长文件名/路径保存失败时安全返回 false/异常，不崩溃 | yes |
| 缺失文件/目录 | `resource.read.missing` / `negative.long_path` | 缺失返回 null/false；超长路径不崩溃 | yes |

## 4. API / 事件 / 动作

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| 事件优先级 | `event.priority_order` | 高优先级先执行，同优先级保持注册顺序 | yes（`EventBusImpl`） |
| 同步派发 | `event.sync_thread` | `Dispatch.SYNC` 在触发线程同步执行 | yes |
| 主线程派发 | `event.main_thread_dispatch` | 后台线程触发 `Dispatch.MAIN_THREAD` 时异步入主线程队列；主线程触发时立即执行 | yes（JUnit 假上下文验证） |
| 异常隔离与移除 | `event.exception_isolation` | 监听器抛异常不影响其他监听器；连续 5 次失败后自动移除 | yes（`EventBusImpl`） |
| 移除监听器 | `event.listener_removal` | `Subscription.close()` 后不再触发 | yes |
| 可取消事件桥接 | `event.cancellable_bridge` | `GameHooks.fireCancellable` 触发 `WarDeclareEvent`，`cancel()` 返回 true；关闭监听后返回 false | yes |
| Hook 参数副本 | `hooks.args_copy` | 一个监听器修改 `args` 不影响其他监听器/后续事件 | yes（`GameHooks`） |
| 非法 id/空输入/越界参数 | `action.invalid_ids` | 所有动作 API 对非法 civ/province/army id、空字符串、NaN/负值/越界返回 `ActionResult.ok()==false`，不抛异常 | yes（`Actions.java`） |
| 非主线程调用 Action | `action.off_main_thread` | 后台线程调用返回失败，reason 含 main thread | yes |
| 主界面/窗口未初始化查询 | `world.pre_init_queries` | `playerCivilization()==null`、`inGame()==false`、内容表查询安全返回 null/空列表、日历不崩溃 | yes |
| 内容表越界 | `content.bounds` | `buildingById(-1/超大)`、`eventById(null)`、`scenarioByTag(null)` 等安全返回 null/空 | yes |
| 重复初始化 | `runtime.repeated_init` | 再次 `SheepApiRuntime.init` 不创建第二套总线/调度器（no-op） | yes（源码判重；内部 API 仅测试使用） |
| 关闭后调用 | `runtime.after_shutdown` | `onShutdown` 清理调度器并触发关闭事件，之后事件发布/查询不崩溃 | yes（JUnit 假上下文） |

## 5. 规则与脚本

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| 规则清单加载 | `rules.manifest_loaded` | `mod.json` 的 `rules` 文件被加载，`RuleEngine.loadedRules()` 包含 `sheep.gauntlet:rules/gauntlet.json` | yes；PC 真实启动若受 `SheepRuntime.initMods` 顺序影响可能 FAIL（见下文疑似 bug） |
| 多 action / 占位符 / cancel | `rules.multi_action_placeholder_cancel` | 多个 `do` 顺序执行；`{event.x}`、`$event.x`、`$player` 替换；`cancel:true` 取消 Cancellable 事件；缺失占位符替换为空或保留（记录实际） | yes |
| 缺字段/类型错误 | `rules.missing_fields_type` | 缺 `on`、未知事件、非法 JSON/空文件/缺失文件只记录 `[rules:...]` error，不影响 good 规则；加载列表可能包含 0 条规则的合法文件 | yes |
| 规则 `when`/`do` 类型错误 | `rules.priority`（附带记录） | `when` 非对象被当作无条件、`do` 非数组被当作空数组（当前实现静默接受，标 WARN） | partial（`RuleEngine` 源码行为，文档未明确） |
| 空脚本/缺失/语法错误 | `rules.empty_missing_syntax` | 空/缺失/语法错误规则文件跳过并记录 error，不崩溃 | yes |
| 未知 action | `rules.unknown_action` | 记录 warning 并跳过该 action，其余 action 继续 | yes（`RULES.md` §3） |
| 规则优先级 | `rules.priority` | `RULES.md` 无 `priority` 字段，规则仅按声明顺序注册；标 WARN/N/A，不臆造语法 | na（依据 `RULES.md` 字段表） |
| 规则热重载 | `rules.hot_reload_idempotent` | `reloadAll` 后旧监听器释放，新规则加载一次生效，不重复触发/重复计数 | yes |
| 脚本加载/Android 跳过 | `script.loaded_or_skipped` | PC+Nashorn 加载 `scripts/gauntlet.js`；Android 无 Nashorn 时记录跳过且 Mod 继续运行 | yes（PC）/ partial（Android 跳过，见 `PLATFORMS.md`） |
| 空/缺失/语法错误脚本 | `script.empty_missing_syntax` | 空脚本成功加载；缺失/语法错误记录 `[script:...]` error 并计入 loadFailure，不影响其他脚本/Mod | yes |
| 运行时异常 | `script.runtime_exception_isolation` | 监听器抛异常被 ScriptFacade 捕获、记录 error，不影响其他监听器/事件总线 | yes |
| 监听器异常后禁用脚本 | `script.listener_error_disable_contract` | `SCRIPTING.md`/`API.md` 称监听器异常后禁用该脚本；当前实现只记错仍保持 active——若未禁用标 FAIL | 预期 yes；若不符标 FAIL（疑似文档/实现不一致） |
| 监听器移除 | `script.listener_removal` | 脚本关闭 `Subscription` 后不再触发，quota 计数释放 | yes |
| 定时任务取消 | `script.scheduler_cancel` | `scheduleFrames/Seconds` 返回句柄可 `cancel()`；取消后不再执行；`dispose` 清理任务 | yes |
| 日志/监听/调度配额 | `script.log_quota` | 超日志配额后抑制并仅警告一次；监听/调度配额超限抛 `IllegalStateException` | yes（`SCRIPTING.md` §6） |
| 沙箱边界 | `script.sandbox_boundary` | `Java.type('java.io.File')` 被 ClassFilter 拦截，白名单 `java.lang.Math` 与 `Sheep` 可用 | yes（PC；Android N/A） |
| 脚本热重载幂等 | `script.hot_reload_idempotent` | `reloadAll` 释放旧监听器/任务，重新加载后监听器只触发一次，`loadFailureCount` 重置 | yes |

## 6. UI

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| overlay 重复 id / show-close-reopen | `ui.overlay.registry_duplicate_reopen` | 同 id 替换旧 overlay 并调用旧 `dispose`；remove 后 `hasOverlay=false`；reopen 成功 | yes |
| 非法参数 | `ui.overlay.invalid_args` | 空/`null` id、`null` layer/overlay 被显式拒绝（抛异常被测试捕获） | yes |
| 与 F10 Mod Manager 共存 | `ui.overlay.modmanager_coexist` | 程序化 open/close ModManager 不残留 overlay；初始化后 F10 快捷键由内置绑定持有 | yes（`API.md` §3.5） |
| Screen replace/restore | `ui.screen.replace_restore` | 未激活时 replace/restore 不崩溃，状态可查询；不替换真实主菜单以免抢焦点（未激活直接 `UiScreen` 不会被 dispose，仅记录） | yes（`Api.md` 仅要求替换/恢复；未激活 dispose 为当前实现细节） |
| 默认字体/CJK/缺字体/长文本/空文本/尺寸 | `ui.widgets.font_text_sizes` | 默认 CJK 字体路径已配置；空文本、超长中文（限长）、0/负/超大尺寸控件构造不崩溃；缺字体抛出可捕获异常 | yes（`UI` 延迟到首帧探针执行） |
| 点击/焦点边界 | `ui.widgets.click_focus_boundary` | 探针 overlay 置于 HUD/DEBUG 且不可见/不拦截输入；不新增 MODAL；`NativeUi.queuedMutations` 不被探针污染 | yes |
| 热重载后旧控件残留 | `ui.overlay.old_controls_cleanup`、`ui.reload.old_controls_cleanup` | 替换/移除 overlay 后旧 actor 从 layer 移除、`dispose` 调用；`reloadData` 后活动 overlay 不重复，随后 remove 正确清理 | yes |
| `reloadData` 一致性（运行时） | `overlay.reload.consistency`（延迟阶段） | 首帧后重新调用 `reloadData()` 仍可一致读取本 Mod 的 overlay 虚拟文件/补丁结果 | yes |
| 重型/危险 UI（modal 抢焦点） | `ui.focus_default_safe` | 默认不注册 MODAL/输入捕获/真实按键绑定，仅注册不可见非模态探针；不阻塞启动 | yes（设计约束） |

## 7. Mixin / ASM（仅 PC）

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| manifest/mixin config | `mixin.manifest_config` | `game: ["aoh3-win32-*"]`，mixin 配置位于 jar 根部、`required:false`、`defaultRequire:0` | yes |
| 重载方法 / static / virtual | `mixin.annotations.overloads_static_virtual` | `MenuManager.draw` 两个重载、`Game_Calendar.updateDateNextTurn()V` static、`AA_Game.create/render/dispose` virtual 均有注解且描述符匹配真实签名 | yes（描述符来自适配器/HookTransformer） |
| HEAD / RETURN / TAIL | `mixin.annotations.head_return_tail` | `create` HEAD/RETURN、`dispose` HEAD/TAIL、`render` RETURN 注入点齐全 | yes（Sponge Mixin 0.8.7） |
| cancellable / 参数 / 返回值 | `mixin.annotations.cancellable_args_return` | `MenuManager.actionDown(II)Z` 使用 `CallbackInfoReturnable<Boolean>` + `cancellable=true`；`MenuManager.draw(SpriteBatch)`/int 参数与 `nextDays(int)` 参数透传；**不调用 cancel/setReturnValue，不改危险逻辑** | yes |
| 可选兼容 / 降级 | `mixin.optional_require_zero` | 每处 `@Inject` 显式 `require = 0` 且配置 `required:false`/`defaultRequire:0`，旧版缺失目标时不中止启动 | yes |
| 不打包核心类 | `mixin.package_no_core_classes` | jar 不含 `sheep/loader/**`、`sheep/api/**`、游戏类/资产 | yes（发布守卫/Maven 配置） |
| 真实游戏注入验证 | `mixin.live_game_injection` | 需合法游戏 fixture 实机/离线验证注入命中与日志 | na（本仓库 CI 无游戏文件；仅静态注解/manifest 校验，实机由测试者在游戏目录按 RUNBOOK 验证） |
| `@Redirect`/`@Overwrite`/`@ModifyArg` 等 | `mixin.other_annotations` | 文档称 Sponge Mixin 支持，但本测试 Mod 不修改核心行为；未纳入自动化注入 | na（仅记录，不臆造未验证行为） |

## 8. Android 平台边界

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| 平台能力区分 | `android.platform.detected` | 主 Mod `game` 同时声明 PC/Android；PC Mixin 模块声明 `aoh3-win32-*`；Android DEX 模块声明 `aoh3-android-*` | yes |
| 共享数据/规则/API | `android.resource_config`、`android.rules` | Android 上 `readResource`、配置隔离、规则加载/日志动作可用 | yes（`PLATFORMS.md`） |
| 前导斜杠资源路径（Android） | `android.resource.leading_slash` | `MobileLoaderContext.readResource("/probe.txt")` 按 API.md 应拒绝；若接受则 FAIL（与 PC 同类缺陷） | 预期 yes，实际见报告（疑似 bug） |
| `scripts` 不支持 | `android.scripts.skipped_gracefully` | Android 模块声明脚本但无 Nashorn，日志记录跳过/错误且 Mod 继续加载、不崩溃 | yes（跳过/报错，`PLATFORMS.md`） |
| Mixin/ASM 不支持 | `android.mixin_rejected` | Android 解析器对 `mixins` 给出 “Mixin configs are not supported on Android (ART)” 并禁用该 Mod；本仓库提供负向 fixture 文档指令，不实际打包进 Android 主模块 | yes（代码路径 `ModResolver.validateAndroidCodeMod`）；真机端由负向 fixture 手动验证 |
| DEX 转换 | `android.dex.pack_mod` | `./mvnw -pl examples/gauntlet-android-mod -am package` 得到 JVM jar；用 `sheep-loader-android` 的 `sheep-mobile-patcher.jar pack-mod` 产出含 `classes.dex` + `mod.json` 的 DEX jar | yes（在可用环境实际执行 `pack-mod` 校验） |
| 可取消事件完整支持 | `android.cancel_partial` | 平台矩阵标注 Android `.cancel()` 仅部分接入，不强行断言完整取消 | na/partial（依据 `PLATFORMS.md`） |

## 9. 负向 / 故障注入与压力模式

| 功能点 | 用例 ID | 预期结果 | 是否支持 / 依据 |
|---|---|---|---|
| 坏 JSON | `negative.json.malformed` | 截断、空串、缺引号、未闭合注释/数组均抛 `JsonException`，不静默产生错误数据 | yes |
| Unicode / 控制字符 | `negative.unicode_control` | `\uXXXX` 解析、控制字符输出转义并可 round-trip | yes |
| 超长路径/缺失文件 | `negative.long_path` | 资源/配置超长名称返回 null/false 或受控异常，不崩溃 | yes |
| 无权限路径 | `negative.permission` | 不可写目标 `trySave=false`/`save()` 抛 `IllegalStateException`；无法构造时 WARN/N/A | yes |
| 重复加载/卸载后调用 | `negative.repeated_load`、`runtime.after_shutdown` | 重复解析顺序一致；关闭后事件/查询不崩溃 | yes |
| 主线程/后台线程边界 | `negative.thread_boundary` | 后台调用 Action 返回 failure；`Dispatch.MAIN_THREAD` 入队不阻塞 | yes |
| 随机固定种子 | `negative.random_seeded` | 相同 seed 两次生成序列完全一致 | yes（测试自身使用固定 seed） |
| 压力模式门控 | `stress.gate` | 默认 `stress=false`；仅 `config.json` `stress=true` 或 `SHEEP_GAUNTLET_STRESS=1` 时运行压力用例 | yes |
| 压力事件/并发 | `stress.event_burst`、`stress.concurrent_events` | 有界循环/线程（上限可配置且有硬上限），固定种子，超时等待，输出不刷屏 | yes（测试实现约束） |
| 压力配置/UI/JSON/重载 | `stress.config_roundtrip`、`stress.ui_overlay_churn`、`stress.fuzz_json_seeded`、`stress.overlay_reload` | 全部有界、可恢复、可单独禁用；不触碰存档/游戏文件/网络 | yes |
| 全部用例可单独关闭 | `harness.disable_filter` | 配置 `disabled` / 环境变量 `SHEEP_GAUNTLET_DISABLE` / `SHEEP_GAUNTLET_ONLY` 可关闭或只跑指定前缀用例 | yes |

## 10. 已被 Gauntlet 暴露的疑似加载器缺陷（0.9.3 源码）

1. **非法版本范围使 ModResolver 崩溃**：`SemVer.satisfies` 对非法 requirement（如 `>=abc`）抛 `IllegalArgumentException`，`ModResolver.resolve` 未捕获；`manifest.semver.invalid_range` 计 FAIL。最小复现：`mod.json` 写 `"loaderApi": ">=abc"` 或依赖 `">=abc"`。
2. **PC 端 `sheep.api` 初始化时看不到后续 Mod，导致 scripts/rules 启动时不加载**：`SheepRuntime.initMods()` 逐项加入 `activeMods` 后才调用各 Mod `onLoad`；`sheep.api` 因依赖排序先初始化，此时 `context.loadedMods()` 只有 `sheep.api`，`RuleEngine.loadAll`/`ScriptRuntime.loadAll` 遍历不到其他 Mod；调用 `SheepApi.reloadScripts()`/`reloadRules()`（此时所有 Mod 已加入）后才加载。JUnit `GauntletRuntimeHeadlessTest.desktopInitOrderingBugLeavesLaterModsRulesAndScriptsUnloadedUntilReload` 模拟并复现。Android 端因先构建完整 `activeMods` 再 `initApi()` 不受此影响。
3. **`config(modId, fileName)` 文件名可逃逸配置目录**：`SheepApi.config(modId, "../x.json")` / 绝对路径未被校验；`config.filename_traversal` 计 FAIL（只做路径检查不写入）。
4. **`readResource` 文档称拒绝绝对路径但实现剥离前导 `/`**：桌面 `LoaderContextImpl`/`ResourceManager` 与 Android `MobileLoaderContext` 均如此；`resource.read.leading_slash` 计 FAIL。
5. **脚本监听器异常不会禁用脚本**：`SCRIPTING.md`/`API.md` 与 `ScriptFacade` 实现不一致；JUnit `script.listener_error_disable_contract` 计 FAIL。
6. **未文档化/安全相关行为（WARN/记录）**：重复 JSON 键静默后值覆盖；未知 patch op 延迟到 resolve 报错；`JsonPatchEngine.apply` 失败时已修改传入 root（Overlay 层因每次重新 parse 仍原子回退）；未激活 `UiScreen` restore 不 dispose；`ModConfig.load` 损坏 JSON 无诊断静默回退；规则 `when`/`do` 类型错误静默当作空。
