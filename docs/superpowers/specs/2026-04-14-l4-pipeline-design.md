# L4 全自动闭环工作流 — 定制设计文档

> **项目**：MarkDownApp（Android Markdown 查看器）
> **参考**：L4推进方案-OpenSpec.md（藏宝阁 RN 项目）
> **日期**：2026-04-14
> **状态**：已批准

---

## 一、概述

为本项目实现 L4 全自动闭环工作流。核心目标：`/l4 某某功能` 一条命令，自动完成规划 + 编码 + 自测 + 自修复 + 闭环报告，人工只做最终验收。

### 双轨并行

| | 旧模式（L3） | L4 模式 |
|---|---|---|
| **入口** | `/opsx:propose` → `/opsx:apply` | `/l4 某某功能` |
| **Schema** | `spec-driven`（config.yaml 默认） | `l4-pipeline`（per-change 临时覆盖） |
| **Spec 格式** | WHEN/THEN 场景 + checkbox 验收标准 | + 接口契约表 + ACxx 编号 + Test Hints |
| **测试验证** | 人工设备测试 | 自动测试 + 人工设备验收 |
| **适用场景** | UI 页面快速迭代、改动分散 | 逻辑模块、ViewModel、Repository、DAO、工具类 |

两种模式的 `config.yaml` 保持不变（`schema: spec-driven`），`l4-pipeline` 仅在 `/l4` 命令内部临时生效。

---

## 二、适用性判断标准

### 适合 L4

- ViewModel 逻辑（MarkdownViewModel、HistoryViewModel、LibraryViewModel、ThemeViewModel）
- Repository 逻辑（FileRepository、HistoryRepository、ThemePreferenceRepository、ShareRepository）
- Room DAO 操作、数据转换函数
- 工具类、辅助函数
- Markdown 渲染逻辑、文件处理逻辑

### 不适合 L4（建议用旧模式 /opsx:propose）

- 纯 UI 布局 / 样式调整
- 改动分散在 10+ 个文件
- 快速修复（预计 < 30 分钟完成）
- 纯主题/颜色调整
- 依赖 Native 能力无法本地测试的场景

---

## 三、目录结构与文件清单

```
MarkDownApp/
├── openspec/
│   ├── config.yaml                     # 不动，保持 schema: spec-driven
│   ├── schemas/
│   │   └── l4-pipeline/
│   │       ├── schema.yaml             # L4 工作流定义（6 artifact + apply 指令）
│   │       └── templates/
│   │           ├── proposal.md         # 需求提案模板
│   │           ├── spec.md             # L4 结构化 spec 模板
│   │           ├── review.md           # Spec 审查报告模板
│   │           ├── design.md           # 技术设计模板
│   │           ├── tasks.md            # 实现任务清单模板
│   │           └── test-plan.md        # 测试计划模板
│   ├── specs/                          # 不动
│   └── changes/                        # 不动
├── .claude/
│   └── commands/
│       └── l4.md                       # /l4 一条命令闭环
└── ...
```

**新增文件共 8 个：**
1. `openspec/schemas/l4-pipeline/schema.yaml`
2-7. 6 个 `templates/*.md`
8. `.claude/commands/l4.md`

---

## 四、Artifact 流水线设计

```
proposal → specs → review → design → tasks
                              ↘         ↗
                         test-plan (依赖 specs + review)
```

### 4.1 proposal.md — 需求提案

**依赖**：无
**职责**：说明 WHY — 为什么做，影响什么

内容：
- **Why**：1-2 句话说清楚问题或机会
- **What Changes**：变更内容列表，标注 BREAKING 变更
- **Capabilities**：New / Modified，使用 kebab-case 命名
- **Impact**：受影响的代码、API、依赖

### 4.2 specs/\*\*/\*.md — L4 结构化规格说明

**依赖**：proposal
**职责**：定义系统应该做什么，包含可执行的所有细节

必须包含的章节：
- **需求定义**：每个需求用 `### Requirement: <name>` + 描述（SHALL/MUST），每个场景用 `#### Scenario:` + WHEN/THEN
- **接口契约**：输入参数表（参数名 | 类型 | 必填 | 校验规则 | 默认值）、输出字段表、API/组件接口
- **业务规则**：编号表（R01, R02...）| 规则 | 触发条件 | 处理逻辑
- **边界条件 & 异常处理**：边界值表、异常场景表（错误码 | 场景 | 用户提示 | 处理方式）
- **验收标准**：编号表（AC01, AC02...）| 验收条件 | Assert 伪代码（Kotlin 风格：`assertEquals(expected, actual)`）| 优先级 | 测试类型
- **Test Hints**：mock 策略（MockK）、测试数据约定、测试环境要求
- **明确排除**：Out of Scope 列表
- **Spec Self-Check**：自检 checklist

**与参考文档的适配**：
- Assert 格式从 `expect(x).toBe(y)`（Jest）改为 `assertEquals(expected, actual)`（JUnit）
- Mock 策略从 Jest mock 改为 MockK（`every { } returns`、`coEvery { } returns`）
- 测试环境引用本项目的 Gradle 命令（`./gradlew test`）

### 4.3 review.md — Spec 质量审查

**依赖**：specs
**职责**：PASS/FAIL 门控，确保 spec 可进入编码阶段

检查项（每项 PASS/FAIL）：
1. 接口契约完整性
2. 业务规则枚举
3. 边界条件穷举
4. 验收标准可断言
5. 异常处理
6. 明确排除
7. 场景覆盖
8. Test Hints

结论：PASS 继续 / FAIL 停止（列出阻塞问题）

### 4.4 design.md — 技术设计

**依赖**：proposal + review
**职责**：说明 HOW — 架构、方法、权衡

内容：Context → Goals/Non-Goals → Decisions → Risks/Trade-offs → Migration Plan

### 4.5 tasks.md — 实现任务清单

**依赖**：specs + review + design
**职责**：按依赖排序的任务清单，关联 spec 需求编号

格式：
```
## 1. Setup
- [ ] 1.1 任务描述 [Rxx]
## 2. Core Implementation
- [ ] 2.1 任务描述 [Rxx, Rxx]
## 3. Error Handling
- [ ] 3.1 异常处理 [Rxx]
## 4. Testing
- [ ] 4.1 测试任务 [ACxx]
```

必须包含 Lint 检查任务。

### 4.6 test-plan.md — 测试计划

**依赖**：specs + review
**职责**：从 spec 自动生成的测试计划

覆盖：
- 验收标准测试（每个 ACxx 至少一个用例）
- 边界值测试
- 异常场景测试
- 状态转换测试（如适用）

每个测试用例包含：关联编号、类型（unit / e2e）、描述、Assert 伪代码、优先级。

---

## 五、Apply 阶段（全自动闭环核心）

### 执行流程

1. **读取上下文**：review.md（必须 PASS）、specs/、design.md、tasks.md、test-plan.md
2. **按 tasks.md 逐项实现**：
   - 遵循 spec 接口契约和业务规则
   - 使用项目已有工具（FileRepository、MarkdownViewModel 等）
   - Kotlin 标准导入
   - 不实现 Out of Scope 内容
3. **Lint 检查**：`./gradlew lint`，有错误自动修复
4. **测试执行**（两条路径）：
   - **路径 A（unit test）**：生成 JUnit 测试文件到 `app/src/test/java/com/peng/markdownviewer/`，执行 `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test`，自动修复最多 3 轮（只改代码，不改测试）
   - **路径 B（UI/设备测试）**：生成 Android 设备测试清单，append 到 closure-report.md，等人工验收
5. **输出 closure-report.md**

### 闭环报告格式

```markdown
# L4 闭环报告

## 基本信息
- 需求名称：
- Change ID：
- 开始时间：
- 结束时间：
- 最终结果：成功 / 待设备验收 / 失败

## 实现结果
| 文件 | 说明 | 关联需求 |

## 任务完成情况
完成数/总数：X/Y

## 测试结果

### Unit Tests
| 测试 | 类型 | 关联 AC | 结果 |

### E2E 设备测试
→ 见附带的设备测试清单

## Spec 对照
| 需求编号 | 需求名称 | 实现状态 | 测试状态 |

## 自动修复记录
| 轮次 | 失败原因 | 修复措施 | 结果 |

## 人工关注事项
```

### 约束

- 全程不中断（unit test 路径不需要人工确认）
- 修复 unit test 失败时只改实现代码，不改测试文件
- 每轮修复后跑全量 `./gradlew test`
- 遇到 spec 不明确的地方按最合理理解实现，在报告中标注
- 不实现 Out of Scope 内容
- 无论成功还是失败，都输出 closure-report.md

---

## 六、/l4 命令设计

### 入口

`.claude/commands/l4.md`，接收 `$ARGUMENTS` 作为需求描述。

### 流程

**Step 1：适用性检查** — 判断需求是否适合 L4（参见第二节标准）

**Step 2：Planning** — 调用 OpenSpec propose 流程，临时使用 l4-pipeline schema
- 连续生成所有产物（proposal → specs → review → design → tasks → test-plan）
- review.md 门控：PASS → Step 3，FAIL → 停止列问题

**Step 3：Implementation** — 调用 OpenSpec apply 流程
- 按 tasks.md 逐项编码
- Lint 检查
- 测试（unit 路径自动修复最多 3 轮 / e2e 路径生成设备测试清单）
- 输出 closure-report.md

**Step 4：报告摘要** — 向用户展示实现结果

### 错误处理

| 情况 | 处理 |
|---|---|
| review FAIL | 停止，列出阻塞问题，等用户修复 spec |
| Lint 3 次仍失败 | 停止，列出 Lint 错误 |
| unit test 3 轮修复仍失败 | 输出失败原因（定位到 ACxx/Rxx） |
| 超时（30 分钟） | 输出已完成的 closure-report |

---

## 七、技术适配总结

| 环节 | 参考文档（RN） | 本项目（Android） |
|---|---|---|
| 测试命令 | `yarn local-test` | `ANDROID_HOME=... ./gradlew test` |
| 测试框架 | Jest | JUnit 4 + MockK + Turbine |
| 测试目录 | `__tests__/` | `app/src/test/java/com/peng/markdownviewer/` |
| Assert 格式 | `expect(x).toBe(y)` | `assertEquals(expected, actual)` |
| Mock 格式 | Jest `jest.mock()` | MockK `every { } returns` |
| Lint 命令 | `python3 lint_check.py` | `./gradlew lint` |
| 导入规范 | `&/` `~/` 绝对路径 | Kotlin 标准包导入 |
| 设备测试 | e2e（截图 + 日志） | Android 设备手动验证 |
| 产出语言 | 中文 | 中文 |
