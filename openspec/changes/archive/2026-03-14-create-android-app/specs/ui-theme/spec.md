## ADDED Requirements

### Requirement: Telegram 风格浅色主题
系统 SHALL 提供以白色为主色调、蓝色（#2AABEE）为强调色的浅色主题，风格参考 Telegram。

#### Scenario: 浅色主题外观
- **WHEN** 应用处于浅色模式
- **THEN** 背景为白色/浅灰，文字为深色，强调色元素（顶部栏、按钮、链接）使用 #2AABEE 蓝色

### Requirement: 深色主题
系统 SHALL 提供深色主题，使用深灰色背景和淡蓝色强调色，确保代码块和表格在深色模式下可读性良好。

#### Scenario: 深色主题外观
- **WHEN** 应用处于深色模式
- **THEN** 背景为深灰色（如 #1C1C1E），文字为浅色，强调色使用淡蓝色调

#### Scenario: 代码块深色适配
- **WHEN** 深色模式下渲染代码块
- **THEN** 代码块使用深色主题的语法高亮配色，背景与页面背景有区分度

### Requirement: 主题切换
系统 SHALL 支持在设置中手动切换浅色/深色模式，或设置为跟随系统。

#### Scenario: 手动切换主题
- **WHEN** 用户在设置中选择浅色/深色/跟随系统
- **THEN** 主题立即切换，无需重启应用

#### Scenario: 跟随系统主题
- **WHEN** 用户选择"跟随系统"且系统切换深色模式
- **THEN** 应用自动跟随系统主题变化

### Requirement: 主题偏好持久化
系统 SHALL 持久化存储用户的主题偏好设置。

#### Scenario: 记住主题选择
- **WHEN** 用户设置主题偏好后关闭并重新打开应用
- **THEN** 应用恢复为用户上次选择的主题模式

### Requirement: Material Design 3 设计语言
系统 SHALL 使用 Material Design 3 组件和排版规范，确保 UI 符合现代 Android 设计标准。

#### Scenario: 组件风格一致
- **WHEN** 应用展示 UI 组件（按钮、卡片、列表项等）
- **THEN** 所有组件遵循 Material Design 3 规范，圆角、阴影、字体层级统一
