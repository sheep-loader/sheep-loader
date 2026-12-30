[中文](README.md) | [English](README.en.md)

# Sheep Loader 文档索引

| 文档 | 内容 |
|---|---|
| [使用指南](USAGE.md) | 发布包结构、安装/启动、命令行、安全模式、更新检查、Mod 开发/分发命令、故障排查 |
| [架构说明](ARCHITECTURE.md) | 加载器与 API 实现范围、平台边界、共享核心、已知限制 |
| [构建说明](BUILDING.md) | 从源码构建、打包、模块说明、`runtime-libs/` 获取方式、发布包校验 |
| [API 参考](API.md) | `sheep-api` 完整接口参考（事件/访问器/动作/UI/配置/资源） |
| [API 稳定性规范](API_STABILITY.md) | API 冻结声明、`schemaVersion: 3` 与 `depends` 兼容写法、迁移对照 |
| [API 示例手册](API_COOKBOOK.md) | 常见任务代码示例合集 |
| [Mod 格式](MOD_FORMAT.md) | `mod.json` 字段、目录/JAR Mod 结构、依赖与排序、日志关键字 |
| [数据补丁格式](PATCH_FORMAT.md) | 数据/资源整文件覆盖与 JSON 补丁格式 |
| [语言覆盖格式](LANGUAGE_FORMAT.md) | 语言 properties 覆盖与合并规则 |
| [声明式规则](RULES.md) | 声明式 JSON 规则 |
| [脚本 Mod 文档](SCRIPTING.md) | JavaScript（Nashorn）脚本 Mod、沙箱与配额 |
| [平台能力矩阵](PLATFORMS.md) | PC / Android 平台能力矩阵 |
| [验收清单](TESTING.md) | 1.0 手动验收清单与历史验证记录 |
| [更新日志](CHANGELOG.md) | 版本更新日志与详细版本记录 |
| [第三方声明](THIRD_PARTY.md) | 第三方运行库与许可证声明 |

其他入口：

- 离线 API 函数表：`../site/sheep-api/index.html`（由 `scripts/generate-api-html.py` 生成）
- 贡献与核心改动要求：[贡献指南](https://github.com/sheep-loader/sheep-loader/blob/main/CONTRIBUTING.md)
- 贡献者许可协议：[贡献者许可协议](https://github.com/sheep-loader/sheep-loader/blob/main/CLA.md)
- 安全 / 支持 / 行为准则：[安全策略](https://github.com/sheep-loader/sheep-loader/blob/main/SECURITY.md)、[支持指南](https://github.com/sheep-loader/sheep-loader/blob/main/SUPPORT.md)、[行为准则](https://github.com/sheep-loader/sheep-loader/blob/main/CODE_OF_CONDUCT.md)
- 许可证：`../LICENSE`、`../LICENSE-CLOSED-SOURCE.md`
