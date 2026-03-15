# 图片分享功能设计

## 概述

在 ViewerScreen 的 Markdown 查看页面新增图片分享功能，支持将整篇 Markdown 文档渲染为长图，可保存到本地相册或分享到其他 App。

## 需求

- **截图范围**：整个文档渲染为一张长图
- **入口位置**：TopAppBar 右侧溢出菜单（三点图标），包含"保存为图片"和"分享图片"两个选项
- **图片样式**：纯内容，白色或深色背景，无额外装饰（无标题栏、无水印）
- **深色模式**：图片跟随当前主题（浅色模式白底黑字，深色模式深底白字）

## 技术方案

采用「直接截取 TextView」方案：创建离屏 TextView，复用现有 Markwon 渲染管线，通过 `View.draw(Canvas)` 绘制到 Bitmap。

选择理由：
1. 渲染结果与屏幕显示 100% 一致
2. 复用现有 MarkwonProvider，不引入新依赖
3. 实现简单，符合项目当前架构

## 架构设计

融入现有 MVVM 架构，不新建 ViewModel，在 `MarkdownViewModel` 中扩展分享功能：

```
ViewerScreen (UI 层)
  ├── TopAppBar 溢出菜单 → "保存为图片" / "分享图片"
  └── 触发 ViewModel 方法

MarkdownViewModel (ViewModel 层 — 扩展)
  ├── shareState: StateFlow<ShareState>
  ├── saveAsImage(isDark, viewWidth, context)
  └── shareAsImage(isDark, viewWidth, context)

ShareRepository (Data 层 — 新增)
  ├── renderToBitmap(markdown, isDark, width) → Bitmap
  ├── saveBitmapToGallery(bitmap, fileName) → Uri
  └── saveBitmapToCache(bitmap, fileName) → Uri
```

扩展 MarkdownViewModel 而非新建 ShareViewModel 的理由：分享功能直接依赖当前已加载的 markdown 内容和文件名，放在同一个 ViewModel 中更自然，避免跨 ViewModel 传递数据。

## 图片生成流程

```
用户点击菜单项
  → MarkdownViewModel.saveAsImage / shareAsImage
  → ShareRepository.renderToBitmap(markdownContent, isDark, viewWidth)
      1. 创建离屏 TextView，设置与 MarkdownView 相同的属性
         （Serif 字体、16sp 文字大小、对应主题的文字/背景颜色）
      2. 用 MarkwonProvider.get(isDark) 获取 Markwon 实例
      3. markwon.setMarkdown(textView, content)
      4. textView.measure(widthMeasureSpec, unspecifiedHeightSpec)
      5. textView.layout(0, 0, width, measuredHeight)
      6. 创建 Bitmap(width, height)
      7. Canvas 绘制背景色 + textView.draw(canvas)
      8. 返回 Bitmap
  → 根据操作类型执行保存或分享
```

### 超长文档兜底

Android Canvas 最大高度通常为 16384px。如果 `measuredHeight > maxCanvasHeight`，则分块绘制（每块不超过 maxCanvasHeight），最后纵向拼接为完整长图。大多数 Markdown 文件不会触发此逻辑。

## 状态管理

在 MarkdownViewModel 中新增 ShareState：

```kotlin
sealed class ShareState {
    data object Idle : ShareState()
    data object Processing : ShareState()
    data class Success(val uri: Uri) : ShareState()
    data class Error(val message: String) : ShareState()
}
```

## 保存与分享实现

### 保存到相册

- 使用 `MediaStore.Images` API 写入系统相册
- API 29+（Android 10+）：无需存储权限
- API 26-28：需要 `WRITE_EXTERNAL_STORAGE` 权限，运行时动态申请
- 保存后通过 Snackbar 提示"已保存到相册"

### 分享到其他 App

- 将 Bitmap 保存为临时 PNG 文件到 app cache 目录
- 通过 FileProvider 生成 `content://` URI
- 创建 `Intent.ACTION_SEND`，`type = "image/png"`，附带 URI
- 调用 `startActivity(Intent.createChooser(...))`

### FileProvider 配置

- 在 `AndroidManifest.xml` 中注册 FileProvider
- 新增 `res/xml/file_paths.xml` 声明 cache 目录路径

## UI 交互

### 溢出菜单

- TopAppBar 右侧添加 `IconButton`（`Icons.Default.MoreVert`）
- 点击展开 `DropdownMenu`，包含：
  - "保存为图片"（`Icons.Default.Save` 图标）
  - "分享图片"（`Icons.Default.Share` 图标）
- 仅在 `MarkdownUiState.Success` 状态时显示菜单按钮

### 加载状态

- `ShareState.Processing` 时显示全屏半透明遮罩 + `CircularProgressIndicator`
- 防止用户重复点击

### 结果反馈

- 保存成功：Snackbar 显示"已保存到相册"
- 分享成功：直接打开系统分享面板
- 失败：Snackbar 显示错误信息
- 操作完成后自动将 ShareState 重置为 Idle

## 涉及的文件变更

| 文件 | 变更类型 | 说明 |
|------|---------|------|
| `data/ShareRepository.kt` | 新增 | 图片渲染、保存、缓存逻辑 |
| `viewmodel/MarkdownViewModel.kt` | 修改 | 新增 ShareState、saveAsImage、shareAsImage |
| `ui/screen/ViewerScreen.kt` | 修改 | 添加溢出菜单、加载遮罩、Snackbar |
| `res/xml/file_paths.xml` | 新增 | FileProvider 路径声明 |
| `AndroidManifest.xml` | 修改 | 注册 FileProvider、添加存储权限声明 |
