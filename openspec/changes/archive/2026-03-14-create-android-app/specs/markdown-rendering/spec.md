## ADDED Requirements

### Requirement: 标准 Markdown 元素渲染
系统 SHALL 支持渲染所有 CommonMark 标准 Markdown 元素，包括：标题（h1-h6）、段落、粗体、斜体、删除线、有序列表、无序列表、嵌套列表、链接、图片、行内代码、块引用、水平分割线。

#### Scenario: 渲染标题层级
- **WHEN** Markdown 文件包含 h1 到 h6 标题
- **THEN** 系统按层级渲染为不同大小和权重的文本，层级区分清晰

#### Scenario: 渲染内联样式
- **WHEN** Markdown 文件包含粗体、斜体、删除线、行内代码
- **THEN** 系统正确渲染对应的文本样式，支持嵌套组合（如粗斜体）

#### Scenario: 渲染列表
- **WHEN** Markdown 文件包含有序列表、无序列表或嵌套列表
- **THEN** 系统渲染正确的列表符号/编号，嵌套层级缩进清晰

#### Scenario: 渲染链接和图片
- **WHEN** Markdown 文件包含链接和图片
- **THEN** 链接可点击并跳转至浏览器，图片异步加载并显示

### Requirement: 代码块语法高亮
系统 SHALL 支持围栏代码块渲染，提供语法高亮、行号显示和一键复制功能。

#### Scenario: 带语言标识的代码块
- **WHEN** Markdown 包含指定语言的围栏代码块（如 ```kotlin、```python）
- **THEN** 系统以对应语言的语法高亮规则渲染代码，背景使用区别于正文的颜色

#### Scenario: 代码块行号显示
- **WHEN** 代码块渲染完成
- **THEN** 代码块左侧显示行号，行号颜色与代码区分

#### Scenario: 代码块一键复制
- **WHEN** 用户点击代码块上的复制按钮
- **THEN** 代码内容复制到系统剪贴板，并显示复制成功的反馈提示

#### Scenario: 无语言标识的代码块
- **WHEN** Markdown 包含未指定语言的围栏代码块
- **THEN** 系统以纯文本样式渲染代码块，不应用语法高亮，但保留背景色和行号

### Requirement: 表格渲染
系统 SHALL 支持 GFM（GitHub Flavored Markdown）表格渲染，提供横向滚动和斑马纹样式。

#### Scenario: 基本表格渲染
- **WHEN** Markdown 文件包含 GFM 格式的表格
- **THEN** 系统渲染为带边框/分隔线的表格，表头行使用加粗或区分背景

#### Scenario: 宽表格横向滚动
- **WHEN** 表格列数较多导致宽度超出屏幕
- **THEN** 表格支持横向滚动查看完整内容，不会截断或换行变形

#### Scenario: 表格斑马纹
- **WHEN** 表格包含多行数据
- **THEN** 奇偶行使用不同背景色（斑马纹），提高可读性

#### Scenario: 表格对齐
- **WHEN** 表格定义了列对齐方式（左对齐、居中、右对齐）
- **THEN** 系统按指定方式对齐单元格内容

### Requirement: 块引用渲染
系统 SHALL 支持块引用渲染，包括嵌套引用，使用左侧彩色竖条标识。

#### Scenario: 块引用显示
- **WHEN** Markdown 文件包含块引用（>）
- **THEN** 系统在引用文本左侧显示彩色竖条，引用文本缩进并使用区分样式

#### Scenario: 嵌套块引用
- **WHEN** Markdown 文件包含嵌套块引用
- **THEN** 每层嵌套增加缩进和独立的左侧竖条
