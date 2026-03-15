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
  ├── 观察 ShareState，触发 ViewModel 方法
  └── 当 ShareState.Success 时启动分享 Intent（UI 层职责）

MarkdownViewModel (ViewModel 层 — 扩展，继承 AndroidViewModel)
  ├── shareState: StateFlow<ShareState>
  ├── saveAsImage(isDark, viewWidth)    // 不接收 context，使用 application context
  ├── shareAsImage(isDark, viewWidth)   // 生成 Uri 后通过 ShareState.Success 传递
  └── resetShareState()

ShareRepository (Data 层 — 新增，构造时接收 Application context)
  ├── renderToBitmap(markdown, isDark, width) → Bitmap
  ├── saveBitmapToGallery(bitmap, fileName) → Uri
  └── saveBitmapToCache(bitmap, fileName) → Uri
```

### 关键设计决策

- **扩展 MarkdownViewModel** 而非新建 ShareViewModel：分享功能直接依赖当前已加载的 markdown 内容和文件名，放在同一个 ViewModel 中更自然。
- **使用 Application context**：ShareRepository 在构造时接收 Application context（与 FileRepository 模式一致），避免在 ViewModel 方法签名中传递 Activity context 造成内存泄漏。
- **分享 Intent 在 UI 层启动**：ViewModel 只负责生成可分享的 Uri（通过 `ShareState.Success` 传递），ViewerScreen 观察该状态并启动 `Intent.createChooser`，保持 MVVM 职责分离。

## 图片生成流程

```
用户点击菜单项
  → MarkdownViewModel.saveAsImage / shareAsImage（如果当前已在 Processing 状态则忽略）
  → ShareRepository.renderToBitmap(markdownContent, isDark, viewWidth)
      1. 创建离屏 TextView，设置与 MarkdownView 相同的属性
         （Serif 字体、16sp 文字大小、显式设置文字/背景颜色，不依赖 ?attr/ 主题资源引用）
      2. 在主线程：用 MarkwonProvider.get(isDark) 获取 Markwon 实例，markwon.setMarkdown(textView, content)
      3. textView.measure(widthMeasureSpec, unspecifiedHeightSpec)
      4. textView.layout(0, 0, width, measuredHeight)
      5. 检查 measuredHeight，若超过最大限制（30000px）则拒绝并返回错误
      6. 创建 Bitmap(width, height, Config.RGB_565)（无透明需求，内存减半）
      7. Canvas 绘制背景色 + textView.draw(canvas)
      8. 返回 Bitmap
  → 根据操作类型执行保存或分享
```

### 线程模型

- Markwon 实例创建和 `setMarkdown` 在主线程执行（因为涉及 View 操作）
- Bitmap 创建和文件 IO 在 `Dispatchers.IO` 执行

### 超长文档兜底

- Android Canvas 最大高度通常为 16384px。如果 `measuredHeight > 16384px`，则分块绘制（每块不超过 16384px），最后纵向拼接为完整长图。
- 设置硬上限 30000px（约 30000 × 1080 × 2 bytes ≈ 62MB），超过此高度直接拒绝并显示错误提示"文档过长，无法生成图片"。

## 状态管理

在 MarkdownViewModel 中新增 ShareState：

```kotlin
sealed class ShareState {
    data object Idle : ShareState()
    data object Processing : ShareState()
    data class SaveSuccess(val uri: Uri) : ShareState()      // 保存到相册成功
    data class ShareReady(val uri: Uri) : ShareState()        // 分享 Uri 已就绪，UI 层启动 Intent
    data class Error(val message: String) : ShareState()
}
```

ViewModel 提供 `resetShareState()` 方法，在 UI 层处理完 Success 状态后调用。同时，`saveAsImage` / `shareAsImage` 在 `shareState.value is Processing` 时直接返回，防止重复触发。

## 保存与分享实现

### 保存到相册

- 使用 `MediaStore.Images` API 写入系统相册
- API 29+（Android 10+）：无需存储权限
- API 26-28：需要 `WRITE_EXTERNAL_STORAGE` 权限，运行时动态申请
  - ViewerScreen 中使用 `rememberLauncherForActivityResult(RequestPermission())` 请求权限
  - 用户拒绝权限时：Snackbar 提示"需要存储权限才能保存图片"，不再重复请求
- 保存后通过 Snackbar 提示"已保存到相册"

### 分享到其他 App

- 将 Bitmap 保存为临时 PNG 文件到 app cache 目录（`cacheDir/share_images/`）
- 每次分享前清理该目录下的旧文件，避免缓存堆积
- 通过 FileProvider 生成 `content://` URI
- UI 层观察 `ShareState.ShareReady`，创建 `Intent.ACTION_SEND`（`type = "image/png"`），调用 `context.startActivity(Intent.createChooser(...))`

### FileProvider 配置

- `AndroidManifest.xml` 中注册：
  ```xml
  <provider
      android:name="androidx.core.content.FileProvider"
      android:authorities="${applicationId}.fileprovider"
      android:exported="false"
      android:grantUriPermissions="true">
      <meta-data
          android:name="android.support.FILE_PROVIDER_PATHS"
          android:resource="@xml/file_paths" />
  </provider>
  ```
- `res/xml/file_paths.xml`：
  ```xml
  <paths>
      <cache-path name="share_images" path="share_images/" />
  </paths>
  ```

## UI 交互

### 溢出菜单

- TopAppBar 右侧添加 `IconButton`（`Icons.Default.MoreVert`，contentDescription = "更多选项"）
- 点击展开 `DropdownMenu`，包含：
  - "保存为图片"（`Icons.Default.Save` 图标）
  - "分享图片"（`Icons.Default.Share` 图标）
- 仅在 `MarkdownUiState.Success` 状态时显示菜单按钮

### 加载状态

- `ShareState.Processing` 时显示全屏半透明遮罩 + `CircularProgressIndicator`
- ViewModel 层也做防重复保护（Processing 状态下忽略新请求）

### 结果反馈

- 保存成功：Snackbar 显示"已保存到相册"
- 分享就绪：UI 层直接打开系统分享面板
- 失败：Snackbar 显示错误信息
- 操作完成后 UI 层调用 `resetShareState()` 重置为 Idle

## 涉及的文件变更

| 文件 | 变更类型 | 说明 |
|------|---------|------|
| `data/ShareRepository.kt` | 新增 | 图片渲染、保存到相册、缓存到临时目录 |
| `viewmodel/MarkdownViewModel.kt` | 修改 | 新增 ShareState、shareState、saveAsImage、shareAsImage、resetShareState |
| `ui/screen/ViewerScreen.kt` | 修改 | 添加溢出菜单、加载遮罩、Snackbar、分享 Intent 启动、权限请求 |
| `res/xml/file_paths.xml` | 新增 | FileProvider 路径声明 |
| `AndroidManifest.xml` | 修改 | 注册 FileProvider、添加 WRITE_EXTERNAL_STORAGE 权限声明 |
