## 1. 项目初始化

- [x] 1.1 使用 Android Studio 创建新项目，包名 `com.peng.markdownviewer`，最低 API 26，Kotlin + Compose 模板，AGP 9.1.0 + Gradle 9.3.1 + JDK 17
- [x] 1.2 配置 `build.gradle`，添加依赖：Markwon（core、tables、strikethrough、html、syntax-highlight）、Prism4j、Material 3、Navigation Compose、DataStore Preferences，compileSdk/targetSdk 36
- [x] 1.3 创建项目包结构：`ui/`、`ui/theme/`、`ui/screen/`、`ui/component/`、`markdown/`、`data/`、`viewmodel/`

## 2. 主题系统

- [x] 2.1 定义 Telegram 风格 `lightColorScheme`（白底、#2AABEE 强调色）和 `darkColorScheme`（深灰底、淡蓝强调色）
- [x] 2.2 定义 Typography 排版规范，设置字体层级
- [x] 2.3 创建 `ThemePreferenceRepository`，使用 DataStore 持久化主题偏好（浅色/深色/跟随系统）
- [x] 2.4 创建 `ThemeViewModel`，管理主题状态和切换逻辑
- [x] 2.5 实现 `AppTheme` Composable，根据偏好动态应用主题

## 3. Markdown 渲染引擎

- [x] 3.1 创建 `MarkwonProvider`，配置 Markwon 实例，注册 core、tables、strikethrough 插件
- [x] 3.2 集成 Prism4j 语法高亮插件，配置浅色/深色两套高亮主题
- [x] 3.3 自定义代码块渲染：添加行号显示和复制按钮覆盖层
- [x] 3.4 自定义表格插件：用 `HorizontalScrollView` 包装表格视图，实现横向滚动
- [x] 3.5 自定义表格样式：斑马纹行背景、表头加粗/背景色、列对齐
- [x] 3.6 自定义块引用样式：左侧彩色竖条、缩进、嵌套层级
- [x] 3.7 创建 `MarkdownView` Composable，使用 `AndroidView` 包装 `TextView` 承载 Markwon 渲染结果
- [x] 3.8 确保所有 Markdown 元素在浅色和深色模式下样式正确

## 4. 文件处理

- [x] 4.1 在 `AndroidManifest.xml` 注册 Intent Filter，支持 `.md` 和 `.markdown` 文件类型
- [x] 4.2 注册分享菜单接收器（ACTION_SEND），接收 Markdown 文件
- [x] 4.3 创建 `FileRepository`，通过 ContentResolver 读取文件内容，处理 UTF-8 编码
- [x] 4.4 创建 `MarkdownViewModel`，管理文件读取状态（加载中/成功/失败）和渲染内容

## 5. 应用框架与页面

- [x] 5.1 配置 Navigation Compose 导航图：主屏幕、查看页面、设置页面
- [x] 5.2 实现主屏幕：应用标题、"打开文件"按钮（调起系统文件选择器）、简洁布局
- [x] 5.3 实现查看页面：顶部应用栏（文件名 + 返回按钮）、可滚动 Markdown 渲染区域
- [x] 5.4 实现加载状态：文件加载/渲染中显示进度指示器
- [x] 5.5 实现错误状态：文件读取失败时显示友好错误提示
- [x] 5.6 实现设置页面：主题切换选项（浅色/深色/跟随系统）
- [x] 5.7 处理 Intent 入口：从文件管理器/分享菜单打开时直接跳转查看页面

## 6. 集成与完善

- [x] 6.1 处理 Activity 的 `onCreate` Intent 和 `onNewIntent`，统一文件打开入口
- [x] 6.2 添加应用图标和启动画面
- [x] 6.3 用多种 Markdown 示例文件测试渲染效果（代码块、表格、嵌套列表、长文档）
- [x] 6.4 测试深色/浅色模式切换，确保所有页面和渲染元素适配正确
