/**
 * HTML 渲染模式运行时（design D3/D5/D6/D7）。
 * 由 Kotlin 注入到文档尾部，与 Native 桥（addJavascriptInterface）通信。
 * 依赖：katex.min.js、auto-render.min.js（均由虚拟域拦截器从 assets 提供）。
 */
(function () {
  'use strict';

  // MvViewer 尽早挂载：后续任何阶段抛错都不影响命令通道可用
  window.MvViewer = {
    setTheme: setTheme,
    doSearch: doSearch,
    clearSearch: clearSearch,
    gotoMark: gotoMark,
    gotoHeading: gotoHeading,
    reportScroll: reportScroll
  };

  // 启动期任何未捕获错误经原生桥上报（桥不依赖 MvViewer）
  window.onerror = function (msg, src, line) {
    if (window.Native && window.Native.onBootError) {
      try { window.Native.onBootError(String(msg) + ' @' + src + ':' + line); } catch (e) {}
    }
    return false;
  };

  var settled = false;
  var settleTimer = null;
  var searchMarks = [];
  var currentMark = -1;
  var lastScrollY = 0;
  var lastActiveHeading = -1;

  function callNative(fn, args) {
    var bridge = window.Native;
    // this 必须绑定注入对象本身：apply(null) 会被 JavaBridge 拒绝并抛错
    if (bridge && typeof bridge[fn] === 'function') {
      try { bridge[fn].apply(bridge, args); } catch (e) { /* 桥未就绪 */ }
    }
  }

  function inSkippedTree(el, skipCode) {
    var p = el;
    while (p && p !== document.body) {
      var tag = p.tagName;
      if (tag === 'SCRIPT' || tag === 'STYLE') return true;
      // 文本节点等无 classList，需判空
      if (p.classList && p.classList.contains('katex')) return true;
      if (skipCode && (tag === 'CODE' || tag === 'PRE')) return true;
      p = p.parentElement;
    }
    return false;
  }

  // --- 数学公式（design D3）---
  // GFM 解析器已把 $...$ / $$...$$ 转为 <span class="math" inline="...">，
  // 此处直接对每个 span 调 KaTeX render（不依赖定界符扫描）；
  // 含 CJK 的 span 已在生成侧还原为纯文本。正文手写 \(..\)/\[..\] 兜底走 auto-render。

  function renderMath() {
    if (window.katex && katex.render) {
      var spans = document.querySelectorAll('span.math');
      for (var i = 0; i < spans.length; i++) {
        var el = spans[i];
        var tex = el.textContent || '';
        var display = el.getAttribute('inline') === 'false';
        try {
          katex.render(tex, el, { displayMode: display, throwOnError: false, trust: false });
        } catch (e) { /* 保留 TeX 原文 */ }
      }
    }
    if (window.renderMathInElement) {
      window.renderMathInElement(document.body, {
        delimiters: [
          { left: '\\[', right: '\\]', display: true },
          { left: '\\(', right: '\\)', display: false }
        ],
        throwOnError: false,
        strict: false,
        trust: false
      });
    }
  }

  // --- 页内搜索（design D5）---
  // 遍历文本节点 → <mark> 包裹 → 桥回传总数/当前序号；公式（.katex）与脚本样式跳过。

  function clearSearch() {
    searchMarks.forEach(function (m) {
      var parent = m.parentNode;
      if (!parent) return;
      parent.replaceChild(document.createTextNode(m.textContent), m);
      parent.normalize();
    });
    searchMarks = [];
    currentMark = -1;
    callNative('onSearchResult', [0, -1]);
  }

  function doSearch(query) {
    clearSearch();
    if (!query) return 'empty';
    var lq = query.toLowerCase();
    var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, {
      acceptNode: function (n) {
        if (!n.nodeValue || !n.nodeValue.trim()) return NodeFilter.FILTER_REJECT;
        return inSkippedTree(n, false) ? NodeFilter.FILTER_REJECT : NodeFilter.FILTER_ACCEPT;
      }
    });
    var nodes = [];
    while (walker.nextNode()) nodes.push(walker.currentNode);

    nodes.forEach(function (node) {
      var lower = node.nodeValue.toLowerCase();
      var idx = lower.indexOf(lq);
      while (idx !== -1) {
        var mark = document.createElement('mark');
        mark.setAttribute('data-mv', '1');
        var range = document.createRange();
        range.setStart(node, idx);
        range.setEnd(node, idx + query.length);
        try {
          range.surroundContents(mark);
        } catch (e) {
          break;
        }
        searchMarks.push(mark);
        // surroundContents 把命中段挪进 mark，继续搜索其后的文本片段
        node = mark.nextSibling;
        if (!node || node.nodeType !== 3) break;
        lower = node.nodeValue.toLowerCase();
        idx = lower.indexOf(lq);
      }
    });
    callNative('onSearchResult', [searchMarks.length, searchMarks.length ? 0 : -1]);
    if (searchMarks.length) gotoMark(0, true);
  }

  function gotoMark(i, instant) {
    if (i < 0 || i >= searchMarks.length) return;
    if (currentMark >= 0 && searchMarks[currentMark]) {
      searchMarks[currentMark].classList.remove('mv-cur');
    }
    currentMark = i;
    var m = searchMarks[i];
    m.classList.add('mv-cur');
    // scrollBy 在此 WebView 视口下不生效，统一用 scrollTo 绝对定位
    var top = m.getBoundingClientRect().top + window.scrollY - window.innerHeight / 2;
    window.scrollTo({ top: Math.max(0, top), behavior: 'smooth' });
    callNative('onSearchResult', [searchMarks.length, i]);
  }

  // --- 主题（design D7）：CSS 变量即时换肤，不 reload ---

  function setTheme(vars) {
    for (var k in vars) {
      document.documentElement.style.setProperty(k, vars[k]);
    }
  }

  // --- 阅读进度（design D6）---
  // KaTeX/图片异步渲染会改变页高：ResizeObserver 观察到高度稳定后才落位恢复；
  // 恢复前不产生保存回调，稳定后的高度变化重报基准。

  function scrollMax() {
    return Math.max(0, document.documentElement.scrollHeight - window.innerHeight);
  }

  function reportActiveHeading() {
    var hs = document.querySelectorAll('h1,h2,h3,h4,h5,h6');
    if (!hs.length) return;
    var active = 0;
    for (var i = 0; i < hs.length; i++) {
      if (hs[i].getBoundingClientRect().top <= 48) {
        active = i;
      } else {
        break;
      }
    }
    if (active !== lastActiveHeading) {
      lastActiveHeading = active;
      callNative('onActiveHeadingChange', [active]);
    }
  }

  function reportScroll() {
    var max = scrollMax();
    if (max > 0) callNative('onScrollChange', [Math.round(window.scrollY), max]);
    reportActiveHeading();
  }

  // 滚动上报零防抖：进度线需逐帧跟随手势；持久化由原生侧 600ms 防抖负责
  window.addEventListener('scroll', function () {
    if (!settled) return;
    var y = window.scrollY;
    var delta = y - lastScrollY;
    if (Math.abs(delta) > 12 || y <= 8) {
      callNative('onScrollDirection', [delta > 0 && y > 48, Math.round(y)]);
      lastScrollY = y;
    }
    reportScroll();
  });

  function onSettled() {
    settled = true;
    var max = scrollMax();
    if (window.MV_RESTORE > 0 && max > 0) {
      window.scrollTo(0, window.MV_RESTORE * max);
    }
    reportScroll();
  }

  if (window.ResizeObserver) {
    var ro = new ResizeObserver(function () {
      if (settled) { reportScroll(); return; }
      if (settleTimer) clearTimeout(settleTimer);
      settleTimer = setTimeout(onSettled, 400);
    });
    ro.observe(document.body);
    // 兜底：即使无任何 resize（静态文档）也要结束等待
    setTimeout(function () {
      if (!settled) onSettled();
    }, 2000);
  } else {
    window.addEventListener('load', onSettled);
  }

  // --- TOC 跳转：DOM 中的标题顺序与 Kotlin 侧 AST 大纲一致 ---
  // scrollIntoView 在 WebView + body max-width 布局下可能不滚动，
  // 用 getBoundingClientRect + scrollTo 绝对坐标硬方案。

  function gotoHeading(i) {
    var hs = document.querySelectorAll('h1,h2,h3,h4,h5,h6');
    var h = hs[i];
    if (!h) return 'miss:' + i + '/' + hs.length;
    var top = h.getBoundingClientRect().top + window.scrollY - 8;
    window.scrollTo({ top: Math.max(0, top), behavior: 'smooth' });
    return 'ok:' + i + '/' + hs.length + '@' + Math.round(top) + ',viewer=' + (window.MvViewer === window.MvViewer);
  }

  // --- 图片点击缩放（design D4）：回传 data-mv-img，Kotlin 查映射表 ---

  document.addEventListener('click', function (e) {
    var t = e.target;
    while (t && t !== document.body) {
      if (t.tagName === 'IMG' && t.hasAttribute('data-mv-img')) {
        e.preventDefault();
        e.stopPropagation();
        callNative('onImageClick', [t.getAttribute('data-mv-img')]);
        return;
      }
      t = t.parentElement;
    }
  }, false);

  // --- 宽表格横向滚动容器 ---

  function enhanceTables() {
    var tables = document.querySelectorAll('table');
    for (var i = 0; i < tables.length; i++) {
      var tbl = tables[i];
      if (tbl.parentElement && tbl.parentElement.classList.contains('mv-table-wrap')) continue;
      var wrap = document.createElement('div');
      wrap.className = 'mv-table-wrap';
      tbl.parentNode.insertBefore(wrap, tbl);
      wrap.appendChild(tbl);
    }
  }

  // --- 代码块头部：语言标签 + 折行切换 + 一键复制 ---

  function enhanceCodeBlocks() {
    var pres = document.querySelectorAll('pre');
    for (var i = 0; i < pres.length; i++) {
      var pre = pres[i];
      if (pre.parentElement && pre.parentElement.classList.contains('mv-code-wrap')) continue;
      var code = pre.querySelector('code');
      var cls = code ? (code.className || '') : '';
      var langMatch = cls.match(/language-([a-zA-Z0-9_+-]+)/);
      var lang = langMatch ? langMatch[1] : '';
      if (window.MV_MERMAID && lang.toLowerCase() === 'mermaid') continue;

      var wrap = document.createElement('div');
      wrap.className = 'mv-code-wrap';

      var header = document.createElement('div');
      header.className = 'mv-code-header';

      var langSpan = document.createElement('span');
      langSpan.className = 'mv-code-lang';
      langSpan.textContent = lang || 'CODE';

      var actions = document.createElement('div');
      actions.className = 'mv-code-actions';

      var wrapBtn = document.createElement('button');
      wrapBtn.type = 'button';
      wrapBtn.className = 'mv-code-btn';
      wrapBtn.textContent = '换行';
      (function (w, b) {
        b.addEventListener('click', function () {
          var on = w.classList.toggle('mv-wrap');
          b.classList.toggle('mv-active', on);
        });
      })(wrap, wrapBtn);

      var copyBtn = document.createElement('button');
      copyBtn.type = 'button';
      copyBtn.className = 'mv-code-btn';
      copyBtn.textContent = '复制';
      (function (c, p, b) {
        b.addEventListener('click', function () {
          var text = (c ? c.textContent : p.textContent) || '';
          callNative('copyText', [text]);
          b.textContent = '已复制';
          b.classList.add('mv-active');
          setTimeout(function () {
            b.textContent = '复制';
            b.classList.remove('mv-active');
          }, 1500);
        });
      })(code, pre, copyBtn);

      actions.appendChild(wrapBtn);
      actions.appendChild(copyBtn);
      header.appendChild(langSpan);
      header.appendChild(actions);

      pre.parentNode.insertBefore(wrap, pre);
      wrap.appendChild(header);
      wrap.appendChild(pre);
    }
  }

  // --- 可选 Mermaid 图表按需联网渲染（默认关闭，不增加 APK 体积）---

  function renderMermaid() {
    if (!window.MV_MERMAID) return;
    var blocks = document.querySelectorAll('pre > code.language-mermaid');
    if (!blocks.length) return;

    var script = document.createElement('script');
    script.src = 'https://cdn.jsdelivr.net/npm/mermaid@11/dist/mermaid.min.js';
    script.async = true;
    script.onload = function () {
      if (!window.mermaid) return;
      try {
        var bg = (window.MV_THEME && window.MV_THEME['--mv-bg']) || '#FFFFFF';
        var isDark = /^#[0-5]/i.test(bg.trim());
        window.mermaid.initialize({ startOnLoad: false, theme: isDark ? 'dark' : 'default', securityLevel: 'strict' });
        for (var i = 0; i < blocks.length; i++) {
          var codeEl = blocks[i];
          var preEl = codeEl.parentElement;
          var container = document.createElement('div');
          container.className = 'mermaid mv-mermaid';
          container.textContent = codeEl.textContent || '';
          preEl.parentNode.replaceChild(container, preEl);
        }
        window.mermaid.run();
      } catch (e) { /* 离线或语法异常时保留原代码块 */ }
    };
    document.body.appendChild(script);
  }

  // --- 启动 ---

  if (window.MV_THEME) setTheme(window.MV_THEME);
  enhanceTables();
  enhanceCodeBlocks();
  renderMath();
  renderMermaid();
})();
