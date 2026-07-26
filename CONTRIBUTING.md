# 贡献指南

欢迎为 Markdown Viewer 贡献代码！无论是修 Bug、加功能、完善文档还是提建议，都非常欢迎。

## 行为准则

参与本项目即代表你同意遵守 [Code of Conduct](CODE_OF_CONDUCT.md)。请在所有交流中保持友善、尊重。

## 开发环境要求

- **JDK** 17+
- **Android SDK**，`compileSdk` 36 / `minSdk` 26
- **Gradle** 9.3.1（仓库自带 `gradlew`，无需本机安装）
- **Android Studio**（推荐最新稳定版）或任意支持 Kotlin 2.1.10 的 IDE

## 如何开始

1. Fork 本仓库并克隆到本地：

   ```bash
   git clone https://github.com/<你的用户名>/MarkDownViewer.git
   cd MarkDownViewer
   ```

2. 在仓库根目录创建 `local.properties`，指向你的 Android SDK 路径（**不要提交此文件**）：

   ```properties
   sdk.dir=/path/to/Android/sdk
   ```

3. 构建并运行：

   ```bash
   ./gradlew assembleDebug          # 构建 Debug APK
   ./gradlew test                   # 运行单元测试
   ```

   APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 提交规范

本项目遵循 [Conventional Commits](https://www.conventionalcommits.org/) 规范，提交信息格式：

```
<type>: <简短描述>
```

常用类型：

- `feat` 新功能
- `fix` Bug 修复
- `refactor` 重构（不改变行为）
- `style` 代码风格 / UI 调整
- `docs` 文档
- `test` 测试
- `chore` 构建 / 工具链

示例：

```
feat: add PDF page jump dialog
fix: eliminate red edge bleed on rounded corners
```

## Pull Request 流程

1. 从 `main` 拉取最新代码，新建分支开发：

   ```bash
   git checkout -b feat/your-feature
   ```

2. 保证改动通过本地测试：

   ```bash
   ./gradlew test
   ```

3. 如果是新功能或修复 Bug，尽量补充对应的单元测试。
4. 提交 PR 时，在描述中说明：**做了什么 / 为什么 / 如何测试**。若有对应 Issue，请关联。
5. 等待 review，根据反馈调整。

## 代码风格

- 遵循现有包结构与命名约定（详见 `CLAUDE.md` 中的架构说明）。
- UI 为 **Material 3 原生**，使用 Compose 实现，不引入 WebView。
- 单模块 MVVM 架构，新增功能请遵循 `data → viewmodel → ui` 分层。

## 报告问题

- 提 Issue 请描述清楚：复现步骤、预期行为、实际行为、设备型号与 Android 版本。
- 安全问题请勿公开 Issue，参考 [SECURITY.md](SECURITY.md)（如有）或私下联系维护者。

感谢你的贡献！
