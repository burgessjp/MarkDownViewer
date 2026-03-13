## ADDED Requirements

### Requirement: 通过文件管理器打开 Markdown 文件
系统 SHALL 注册 `.md` 和 `.markdown` 文件类型的 Intent Filter，使用户可从系统文件管理器直接打开 Markdown 文件。

#### Scenario: 从文件管理器打开
- **WHEN** 用户在系统文件管理器中点击 `.md` 文件
- **THEN** 系统出现在"打开方式"列表中，选择后直接渲染文件内容

#### Scenario: 支持多种文件扩展名
- **WHEN** 用户打开 `.md` 或 `.markdown` 扩展名的文件
- **THEN** 系统均能识别并正确打开渲染

### Requirement: 通过分享菜单接收文件
系统 SHALL 支持从其他应用的分享菜单接收 Markdown 文件。

#### Scenario: 从其他应用分享
- **WHEN** 用户在其他应用中通过分享菜单发送 `.md` 文件
- **THEN** 本应用出现在分享目标列表中，选择后打开并渲染文件内容

### Requirement: 文件内容读取
系统 SHALL 通过 ContentResolver 读取文件内容，兼容 SAF（Storage Access Framework）。

#### Scenario: 读取本地文件
- **WHEN** 应用接收到文件 URI
- **THEN** 系统通过 ContentResolver 读取文件内容，正确处理 UTF-8 编码

#### Scenario: 文件读取失败
- **WHEN** 文件不存在、无权限或编码异常
- **THEN** 系统显示友好的错误提示信息，不崩溃

### Requirement: 显示文件信息
系统 SHALL 在查看页面的顶部栏显示当前打开的文件名。

#### Scenario: 显示文件名
- **WHEN** 文件成功打开
- **THEN** 顶部应用栏显示文件名（不含路径）
