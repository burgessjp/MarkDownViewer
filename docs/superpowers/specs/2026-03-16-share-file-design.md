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

### 1. file_paths.xml

在 `app/src/main/res/xml/file_paths.xml` 中新增 `share_files/` 路径：

```xml
<cache-path name="share_files" path="share_files/" />
```

文件分享使用独立的 `share_files/` 目录，与图片分享的 `share_images/` 分开，避免相互清理时误删。

### 2. ShareRepository

新增 `copyFileToCache(uri: Uri, fileName: String): Result<Uri>` 挂起方法：

- 通过 ContentResolver 读取原始文件输入流
- 写入 `cacheDir/share_files/` 目录
- 写入前清理目录中的旧文件（与 `saveBitmapToCache` 模式一致）
- 通过已有 FileProvider 返回 `content://` URI
- 失败时返回 `Result.failure`，错误信息："无法读取文件" 或 "分享失败"

### 3. MarkdownViewModel

- 新增 `ShareState.ShareFileReady(uri: Uri, mimeType: String)` 状态
- 新增 `shareFile()` 方法：
  - 从 `currentUri` 和 `uiState` 获取文件信息
  - 根据 `uiState` 类型确定 MIME type
  - 调用 `ShareRepository.copyFileToCache()`
  - 更新 `shareState` 为 `ShareFileReady` 或 `Error`
  - 注意：`currentUri` 可能因权限过期不可读（如微信转发的文件），此时 ContentResolver.openInputStream 会抛异常，统一走 Error 路径即可

### 4. ViewerScreen

**菜单可见性调整：**
- 将菜单显示条件从 `Success || PlainText` 扩展为 `Success || PlainText || PdfReady`
- "保存为图片"和"分享图片"仅在 `Success || PlainText` 时显示（依赖 markdownView）
- "分享文件"在所有三种状态下都显示

**新增菜单项：**
- 在 DropdownMenu 中新增"分享文件"菜单项
- 使用 `Icons.AutoMirrored.Filled.Send` 图标（与"分享图片"的 `Icons.Default.Share` 区分）
- 点击后调用 `markdownViewModel.shareFile()`

**处理 ShareFileReady 状态：**
- 在 `LaunchedEffect(shareState)` 中新增 `ShareFileReady` 分支
- 构建 `ACTION_SEND` Intent，设置 `type` 为 `state.mimeType`
- 使用 `Intent.createChooser(shareIntent, "分享文件")` 启动选择器
- 复用已有的 Processing overlay 展示加载状态

## 用户交互流程

1. 用户打开文件 → 进入查看页面
2. 点击右上角三点菜单
3. 点击"分享文件"
4. 显示加载遮罩（已有 Processing overlay）
5. 文件复制完成后弹出系统分享选择器
6. 用户选择目标应用完成分享
