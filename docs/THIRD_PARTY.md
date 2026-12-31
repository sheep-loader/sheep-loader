[中文](THIRD_PARTY.md) | [English](THIRD_PARTY.en.md)

# 第三方声明

Sheep 加载器发行包不包含任何游戏文件、游戏资源或 JRE。

## 项目许可证

sheep-loader、sheep-api、sheep-installer 及随附示例的原创代码采用**双许可证**：

1. **GPL-3.0-or-later**（GNU 通用公共许可证第 3 版或任何后续版本）——见仓库根目录的 `LICENSE` 文件；
2. **Sheep 授权闭源许可证**——见 `LICENSE-CLOSED-SOURCE.md`。只有获得版权持有人**事先书面授权**，才允许闭源使用/修改/分发，需要署名，且不会自动延伸到下游接收者。希望闭源使用或再分发的下游接收者必须向版权持有人另行取得书面授权，否则必须遵守 GPL-3.0-or-later（开源义务）。

没有此类书面授权时，用户只能在 GPL-3.0-or-later 下使用本项目。以下第三方组件仍受其各自许可证约束，项目双许可证不会对其重新授权。

以下第三方组件打包在 `payload/lib/` 中（安装到 `sheep-mod/.sheep/lib/`），由加载器 Agent 在运行时加载：

## SpongePowered Mixin 0.15.5（Fabric 分支，Mixin 0.8.7）

用于 `@Mixin` / `@Inject` / `@Redirect` 等的字节码 Mixin 运行时。文件：`sponge-mixin-0.15.5.jar`。
采用 MIT 许可证——https://github.com/FabricMC/Mixin（见 jar 内的 `LICENSE.txt`）。

## ASM 9.6

文件：`asm-9.6.jar`、`asm-tree-9.6.jar`、`asm-commons-9.6.jar`、`asm-util-9.6.jar`、`asm-analysis-9.6.jar`。
供加载器变换器与 Mixin 运行时使用。

```text
ASM: a very small and fast Java bytecode manipulation framework
Copyright (c) 2000-2011 INRIA, France Telecom
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions
are met:
1. Redistributions of source code must retain the above copyright
  notice, this list of conditions and the following disclaimer.
2. Redistributions in binary form must reproduce the above copyright
  notice, this list of conditions and the following disclaimer in the
  documentation and/or other materials provided with the distribution.
3. Neither the name of the copyright holders nor the names of its
  contributors may be used to endorse or promote products derived from
  this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE
LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF
THE POSSIBILITY OF SUCH DAMAGE.
```

## FlatLaf 3.8.1

`sheep-installer.jar` 的图形安装器/管理器使用 FlatLaf 作为 Swing Look and Feel，并叠加 GTK/libadwaita 风格主题。
FlatLaf 采用 Apache License 2.0——https://github.com/JFormDesigner/FlatLaf （见 jar 内 `META-INF/LICENSE`）。

## libGDX（仅编译期）

`sheep-loader`、`sheep-api` 与示例针对公开的 libGDX 1.10.0 API 编译（支持的最低游戏运行时版本；兼容 2024 构建内置的 1.13.0 运行时）（`Files`、`FileHandle`、Scene2D/Scene2D.UI；Apache 2.0 许可证）。
libGDX 类**不会**被捆绑；运行时由用户自己的 Age of History 3 安装提供。
