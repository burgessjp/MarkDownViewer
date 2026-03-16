# 查看页面分享原始文件

## 概述

在查看页面的三点菜单中添加"分享文件"选项，将当前打开的原始文件分享到其他应用（微信、邮件等）。

## 方案

采用"复制到缓存 + FileProvider"方案：将文件内容复制到 app 缓存目录，通过已有 FileProvider 生成 `content://` URI 进行分享。避免原始 URI 权限传递问题。

## 支持的文件类型

| UI 状态 | MIME type |
|---------|-----------|
| Success (Markdown) | `text/markdown` |
| PlainText | `text/plain` |
| PdfReady | `application/pdf` |

## 改动点

### 1. ShareRepository

新增 `copyFileToCache(uri: Uri, fileName: String): Result<Uri>` 方法：

- 通过 ContentResolver 读取原始文件输入流
- 写入 `cacheDir/share/` 目录（复用已有图片分享的目录）
- 通过已有 FileProvider 返回 `content://` URI
- 失败时返回 `Result.failure`

### 2. MarkdownViewModel

- 新增 `ShareState.ShareFileReady(uri: Uri, mimeType: String)` 状态
- 新增 `shareFile()` 方法：
  - 从 `currentUri` 和 `uiState` 获取文件信息
  - 根据 `uiState` 类型确定 MIME type
  - 调用 `ShareRepository.copyFileToCache()`
  - 更新 `shareState` 为 `ShareFileReady` 或 `Error`

### 3. ViewerScreen

- 在 DropdownMenu 中新增"分享文件"菜单项，位于"分享图片"下方
- 使用 `Icons.Default.Share` 图标
- 所有文件类型（Markdown、PlainText、PDF）都可用（不限于 Success/PlainText）
- 处理 `ShareState.ShareFileReady`：构建 `ACTION_SEND` Intent 并启动分享选择器
- 复用已有的 Processing overlay 展示加载状态

## 用户交互流程

1. 用户打开文件 → 进入查看页面
2. 点击右上角三点菜单
3. 点击"分享文件"
4. 显示加载遮罩（已有 Processing overlay）
5. 文件复制完成后弹出系统分享选择器
6. 用户选择目标应用完成分享
