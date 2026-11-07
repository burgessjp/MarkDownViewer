# MMR uses pure Compose (no reflection), no special rules needed.
# Keep this file for future ProGuard rules if needed.

# HTML 渲染模式：JS 桥经 addJavascriptInterface 由 WebView 反射调用，
# 类名与方法名不可混淆（add-html-render-mode）。
-keepclassmembers class com.peng.markdownviewer.ui.component.** {
    @android.webkit.JavascriptInterface <methods>;
}
