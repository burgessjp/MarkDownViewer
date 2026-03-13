# Markdown 渲染测试

这是一个用于测试 **Markdown Viewer** 渲染效果的示例文件。

## 文本样式

这是 **粗体**，这是 *斜体*，这是 ~~删除线~~，这是 `行内代码`。

也可以 ***粗斜体*** 混合使用。

## 标题层级

### 三级标题
#### 四级标题
##### 五级标题
###### 六级标题

## 列表

### 无序列表
- 项目一
- 项目二
  - 嵌套项目 A
  - 嵌套项目 B
    - 更深层嵌套
- 项目三

### 有序列表
1. 第一步
2. 第二步
   1. 子步骤 2.1
   2. 子步骤 2.2
3. 第三步

## 引用

> 这是一段引用文字。
> 可以包含多行。

> 嵌套引用：
>> 第二层引用
>>> 第三层引用

## 链接与图片

[GitHub](https://github.com)

## 分割线

---

## 代码块

### Kotlin
```kotlin
fun main() {
    val greeting = "Hello, Markdown!"
    println(greeting)

    val numbers = listOf(1, 2, 3, 4, 5)
    numbers.filter { it % 2 == 0 }
           .map { it * 2 }
           .forEach { println(it) }
}

data class User(
    val name: String,
    val email: String,
    val age: Int
)
```

### Python
```python
def fibonacci(n):
    """Generate Fibonacci sequence up to n"""
    a, b = 0, 1
    while a < n:
        yield a
        a, b = b, a + b

for num in fibonacci(100):
    print(num, end=' ')
```

### JSON
```json
{
  "name": "Markdown Viewer",
  "version": "1.0.0",
  "features": [
    "syntax-highlighting",
    "table-support",
    "dark-mode"
  ]
}
```

### 无语言标识的代码块
```
这是一个没有指定语言的代码块
应该以纯文本方式显示
但保留等宽字体和背景色
```

## 表格

### 基本表格

| 功能 | 状态 | 优先级 |
|------|------|--------|
| Markdown 渲染 | 已完成 | 高 |
| 代码块高亮 | 已完成 | 高 |
| 表格支持 | 已完成 | 高 |
| 深色模式 | 已完成 | 中 |
| 文件打开 | 已完成 | 高 |

### 宽表格（需要横向滚动）

| 列1 | 列2 | 列3 | 列4 | 列5 | 列6 | 列7 | 列8 |
|-----|-----|-----|-----|-----|-----|-----|-----|
| 数据A1 | 数据A2 | 数据A3 | 数据A4 | 数据A5 | 数据A6 | 数据A7 | 数据A8 |
| 数据B1 | 数据B2 | 数据B3 | 数据B4 | 数据B5 | 数据B6 | 数据B7 | 数据B8 |
| 数据C1 | 数据C2 | 数据C3 | 数据C4 | 数据C5 | 数据C6 | 数据C7 | 数据C8 |

### 对齐表格

| 左对齐 | 居中 | 右对齐 |
|:-------|:----:|-------:|
| 左 | 中 | 右 |
| Hello | World | 123 |
| 数据 | 测试 | 456 |

## HTML 标签

<details>
<summary>点击展开</summary>

这是被折叠的内容。

</details>

---

*渲染测试完毕* 🎉
