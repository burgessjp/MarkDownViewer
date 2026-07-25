## ADDED Requirements

### Requirement: 应用启动与主屏幕
系统 SHALL 以文档库作为主屏幕，包含打开文件的入口和已打开文档的管理列表。

#### Scenario: 冷启动显示文档库
- **WHEN** 用户直接启动应用（非通过文件打开）
- **THEN** 显示文档库主屏幕，包含搜索与筛选、文档列表（名称、摘要、大小、时间、标签）和右上角"打开文件"入口

#### Scenario: 通过打开按钮选择文件
- **WHEN** 用户点击"打开文件"按钮
- **THEN** 调起系统文件选择器，筛选 `.md` / `.markdown` / `.txt` / `.pdf` 文件

### Requirement: Markdown 查看屏幕
系统 SHALL 提供全屏 Markdown 渲染查看页面，顶部栏显示文件名和操作按钮。

#### Scenario: 查看页面布局
- **WHEN** Markdown 文件渲染完成
- **THEN** 页面包含顶部应用栏（文件名 + 返回按钮）和可滚动的渲染内容区域

#### Scenario: 长文档滚动
- **WHEN** Markdown 文件内容超出一屏
- **THEN** 内容区域支持流畅的垂直滚动

### Requirement: 设置页面
系统 SHALL 提供设置页面，包含主题切换选项。

#### Scenario: 进入设置
- **WHEN** 用户点击主屏幕或查看页面的设置入口
- **THEN** 导航至设置页面，显示主题选择（浅色/深色/跟随系统）

### Requirement: 导航结构
系统 SHALL 使用简洁的页面导航，主屏幕 → 查看页面 / 设置页面，支持返回手势。

#### Scenario: 页面导航
- **WHEN** 用户在查看页面或设置页面点击返回
- **THEN** 返回至主屏幕，动画过渡流畅

### Requirement: 加载状态
系统 SHALL 在文件加载和渲染过程中显示加载指示器。

#### Scenario: 加载中状态
- **WHEN** 文件正在读取或 Markdown 正在渲染
- **THEN** 显示加载动画（如进度条或转圈指示器）

#### Scenario: 加载完成
- **WHEN** 渲染完成
- **THEN** 加载指示器消失，直接显示渲染内容
