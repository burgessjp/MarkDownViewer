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
| **入口** | `/opsx:new` → `/opsx:continue` → `/opsx:apply` | `/l4 某某功能` |
| **Schema** | `spec-driven`（config.yaml 默认） | `l4-pipeline`（per-change 覆盖，不修改 config.yaml） |
| **Spec 格式** | WHEN/THEN 场景 + checkbox 验收标准 | + 接口契约表 + ACxx 编号 + Test Hints + Spec 自检 |
| **测试验证** | 人工设备测试 | 自动测试 + 人工设备验收 |
| **适用场景** | UI 页面快速迭代、改动分散 | 逻辑模块、ViewModel、Repository、DAO、工具类 |

`config.yaml` 保持 `schema: spec-driven` 不变。`l4-pipeline` schema 通过 `openspec change new --schema l4-pipeline` 在 per-change 级别覆盖，不影响全局配置。

### 与现有 OpenSpec 工作流的关系

L4 工作流**绕过**现有的 `/opsx:apply` 技能。原因：
- `/opsx:apply` 设计为分步实现，每个任务需要人工确认
- L4 的 apply 阶段需要全自动执行（编码 → Lint → 测试 → 自动修复 → 报告），中间不中断
- L4 的 `/l4` 命令在 Planning 阶段**复用** OpenSpec CLI（`openspec change new --schema l4-pipeline`、`openspec instructions <artifact>`），但在 Implementation 阶段**自定义执行逻辑**

L4 change 完成后，使用现有的 `/opsx:archive` 进行归档，与旧模式共用归档流程。

---

## 二、适用性判断标准

### 适合 L4

- ViewModel 逻辑（MarkdownViewModel、HistoryViewModel、LibraryViewModel、ThemeViewModel）
- Repository 逻辑（FileRepository、HistoryRepository、ThemePreferenceRepository、ShareRepository）
- Room DAO 操作、数据转换函数
- 工具类、辅助函数
- Markdown 渲染逻辑、文件处理逻辑

### 不适合 L4（建议用旧模式 /opsx:new）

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
│   └── changes/                        # L4 change 也放在这里，与旧模式共用
├── .claude/
│   └── commands/
│       └── l4.md                       # /l4 一条命令闭环
└── ...
```

**新增文件共 8 个：**
1. `openspec/schemas/l4-pipeline/schema.yaml`
2-7. 6 个 `templates/*.md`
8. `.claude/commands/l4.md`

**不动：** `openspec/config.yaml`（保持 `schema: spec-driven`）、`openspec/specs/`、`openspec/changes/`

---

## 四、Schema 注册与 Change 管理

### 4.1 Schema 注册

`openspec/schemas/l4-pipeline/` 目录由 `/l4` 命令的创建步骤手动创建（参考 §八 schema.yaml 和模板文件的完整内容）。OpenSpec CLI 会自动发现 `openspec/schemas/` 下的本地 schema，无需运行 `schema init` 命令。

验证注册成功：
```bash
openspec schemas
# 应显示 l4-pipeline (project-local)
```

### 4.2 Change 创建

`/l4` 命令通过以下方式创建 change：

```bash
openspec change new "<change-name>" --schema l4-pipeline
```

- `<change-name>`：从用户的需求描述中提取，使用 kebab-case 格式（如 `add-batch-discount`）
- 这会在 `openspec/changes/<change-name>/` 下创建 change 目录，包含 `.openspec.yaml`（标记 schema: l4-pipeline）

### 4.3 Change 归档

L4 change 完成后，使用现有归档流程：
```bash
openspec archive "<change-name>"
```
或通过 `/opsx:archive` 命令。归档后 change 移入 `openspec/changes/archive/`。

### 4.4 closure-report.md 输出位置

`closure-report.md` 输出到 change 目录内：
```
openspec/changes/<change-name>/closure-report.md
```
与 proposal.md、tasks.md 等 artifact 并列。归档后随 change 一起保留在 archive 中。

---

## 五、Artifact 流水线设计

```
proposal → specs → review → design → tasks
                              ↘         ↗
                         test-plan (依赖 specs + review)
```

注意：design 和 test-plan 可以在 review PASS 后并行生成。

### 5.1 proposal.md — 需求提案

**依赖**：无
**职责**：说明 WHY — 为什么做，影响什么

内容：
- **Why**：1-2 句话说清楚问题或机会
- **What Changes**：变更内容列表，标注 BREAKING 变更
- **Capabilities**：New / Modified，使用 kebab-case 命名
- **Impact**：受影响的代码、API、依赖

### 5.2 specs/\*\*/\*.md — L4 结构化规格说明

**依赖**：proposal
**职责**：定义系统应该做什么，包含可执行的所有细节

必须包含的章节：
- **需求定义**：每个需求用 `### Requirement: <name>` + 描述（SHALL/MUST），每个场景用 `#### Scenario:` + WHEN/THEN
- **接口契约**：输入参数表（参数名 | 类型 | 必填 | 校验规则 | 默认值）、输出字段表、API/组件接口
- **业务规则**：编号表（R01, R02...）| 规则 | 触发条件 | 处理逻辑
- **边界条件 & 异常处理**：边界值表、异常场景表（错误码 | 场景 | 用户提示 | 处理方式）
- **验收标准**：编号表（AC01, AC02...）| 验收条件 | Assert 伪代码（Kotlin 风格：`assertEquals(expected, actual)`）| 优先级 | 测试类型
- **Test Hints**：mock 策略（MockK：`every { } returns`、`coEvery { } returns`）、Flow 测试策略（Turbine：`testFlow.test { awaitItem() }`）、测试数据约定、测试环境要求
- **明确排除**：Out of Scope 列表
- **Spec Self-Check**：自检 checklist

### 5.3 review.md — Spec 质量审查

**依赖**：specs
**职责**：PASS/FAIL 门控，确保 spec 可进入编码阶段

检查项（每项 PASS/FAIL）：
1. 接口契约完整性
2. 业务规则枚举
3. 边界条件穷举
4. 验收标准可断言（每条含 assert 伪代码）
5. 异常处理
6. 明确排除
7. 场景覆盖
8. Test Hints（含 MockK 策略和 Turbine Flow 测试策略）

结论：PASS 继续 / FAIL 停止（列出阻塞问题）

### 5.4 design.md — 技术设计

**依赖**：proposal + review
**职责**：说明 HOW — 架构、方法、权衡

内容：Context → Goals/Non-Goals → Decisions → Risks/Trade-offs → Migration Plan

### 5.5 tasks.md — 实现任务清单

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

必须包含 Lint 检查任务（运行 `./gradlew lint`）。

### 5.6 test-plan.md — 测试计划

**依赖**：specs + review
**职责**：从 spec 自动生成的测试计划

覆盖：
- 验收标准测试（每个 ACxx 至少一个用例）
- 边界值测试
- 异常场景测试
- 状态转换测试（如适用）

每个测试用例包含：关联编号、类型（unit / e2e）、描述、Assert 伪代码（JUnit 4 风格）、优先级。

---

## 六、Apply 阶段（全自动闭环核心）

L4 的 apply 阶段**不使用** `/opsx:apply` 技能，而是由 `/l4` 命令直接执行自定义的全自动闭环逻辑。

### 执行流程

1. **读取上下文**：review.md（必须 PASS）、specs/、design.md、tasks.md、test-plan.md
2. **按 tasks.md 逐项实现**：
   - 遵循 spec 接口契约和业务规则
   - 使用项目已有工具（FileRepository、MarkdownViewModel 等）
   - Kotlin 标准包导入
   - 不实现 Out of Scope 内容
3. **Lint 检查**：`ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew lint`，有错误自动修复
4. **测试执行**（两条路径）：
   - **路径 A（unit test）**：生成 JUnit 4 测试文件到 `app/src/test/java/com/peng/markdownviewer/`，执行 `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test`，自动修复最多 3 轮（只改代码，不改测试文件）
   - **路径 B（UI/设备测试）**：生成 Android 设备测试清单，append 到 closure-report.md，等人工验收
5. **输出 closure-report.md** 到 `openspec/changes/<change-name>/closure-report.md`

### 自动修复策略

- 只修改实现代码（`app/src/main/` 下的文件），不修改测试文件
- 如果测试断言本身有误（与 spec 不符），在 closure-report.md 中标注，等人工判断
- 每轮修复后运行全量 `./gradlew test`，不只跑失败用例
- 3 轮后仍失败：停止，输出失败报告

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
<!-- spec 不明确的地方、偏离设计的决策、需要确认的边界 -->
```

### 约束

- 全程不中断（unit test 路径不需要人工确认）
- 修复 unit test 失败时只改实现代码，不改测试文件
- 每轮修复后跑全量 `ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test`
- 遇到 spec 不明确的地方按最合理理解实现，在报告中标注
- 不实现 Out of Scope 内容
- 无论成功还是失败，都输出 closure-report.md
- 30 分钟超时为 AI 自监控指南，非技术强制执行。如接近超时，输出已完成的 closure-report 并标注未完成项

---

## 七、/l4 命令设计

### 入口

`.claude/commands/l4.md`，接收 `$ARGUMENTS` 作为需求描述。

### 流程

**Step 1：适用性检查** — 判断需求是否适合 L4（参见第二节标准）
- 适合 → 继续
- 不适合 → 告知用户建议用旧模式，停止

**Step 2：Planning** — 使用 OpenSpec CLI 创建 change 并生成所有 artifact
- `openspec change new "<change-name>" --schema l4-pipeline` 创建 change
- 连续生成所有 artifact（proposal → specs → review → design → tasks → test-plan），通过 `openspec instructions <artifact-id>` 获取每个 artifact 的生成指令
- review.md 门控：PASS → Step 3，FAIL → 停止列问题，等用户修复后重新运行 `/l4`

**Step 3：Implementation** — 自定义全自动闭环（不使用 `/opsx:apply`）
- 按 tasks.md 逐项编码，完成后标记 `[x]`
- Lint 检查 + 自动修复
- 测试执行（unit 路径自动修复最多 3 轮 / e2e 路径生成设备测试清单）
- 输出 closure-report.md 到 change 目录

**Step 4：报告摘要** — 向用户展示 closure-report.md 关键内容

### 错误处理

| 情况 | 处理 |
|---|---|
| `openspec change new` 失败 | 停止，显示 CLI 错误信息 |
| review FAIL | 停止，列出 🔴 阻塞问题，等用户修复 spec 后重新运行 `/l4` |
| Lint 3 次仍失败 | 停止，列出 Lint 错误，等人工介入 |
| unit test 3 轮修复仍失败 | 输出失败原因（定位到 ACxx/Rxx），等人工介入 |
| 超时（30 分钟指南） | 输出已完成的 closure-report，标注未完成项 |

---

## 八、Schema 与模板文件完整内容

### 8.1 schema.yaml

```yaml
name: l4-pipeline
version: 1
description: L4 全自动闭环 - /l4 一键规划+编码+自测+自修复+报告

artifacts:
  # ===== 1. 提案 =====
  - id: proposal
    generates: proposal.md
    description: 需求提案
    template: proposal.md
    instruction: |
      创建需求提案文档，说明 WHY。

      必须包含：
      - **Why**: 1-2 句话说清楚问题或机会。解决什么问题？为什么现在做？
      - **What Changes**: 变更内容的具体列表。标注 **BREAKING** 变更。
      - **Capabilities**:
        - **New Capabilities**: 新增能力，每个对应 specs/<name>/spec.md，使用 kebab-case 命名
        - **Modified Capabilities**: 需求变更的现有能力，检查 openspec/specs/ 中的已有 spec
      - **Impact**: 受影响的代码、API、依赖、系统

      Capabilities 是关键——建立 proposal 和 specs 之间的契约。
      保持简洁（1-2 页），聚焦"为什么"而不是"怎么做"。
    requires: []

  # ===== 2. L4 结构化 Spec =====
  - id: specs
    generates: "specs/**/*.md"
    description: L4 结构化规格说明（含自检）
    template: spec.md
    instruction: |
      创建 L4 级别的结构化 spec 文件，定义系统应该做什么。

      为 proposal 中每个 capability 创建一个 spec 文件：
      - 新能力：specs/<capability>/spec.md
      - 修改能力：specs/<capability>/spec.md（delta 格式）

      ## 必须包含的章节

      ### 需求定义（ADDED/MODIFIED/REMOVED/RENAMED）
      - 每个需求：`### Requirement: <name>` 后跟描述
      - 使用 SHALL/MUST（避免 should/may）
      - 每个场景：`#### Scenario: <name>` 使用 WHEN/THEN 格式
      - 场景必须使用 4 个 #（####），否则会静默失败
      - 每个需求至少一个场景

      ### 接口契约
      输入参数表：参数名 | 类型 | 必填 | 校验规则 | 默认值
      输出字段表：字段名 | 类型 | 说明
      API/组件接口定义

      ### 业务规则
      编号表格：编号（R01,R02...）| 规则 | 触发条件 | 处理逻辑

      ### 边界条件 & 异常处理
      - 边界值场景表格（空值、超长、类型错误等）
      - 异常场景表格（错误码 | 场景 | 用户提示 | 处理方式）
      - 状态转换（如有状态机）

      ### 验收标准（可测试）
      编号表格：编号（AC01,AC02...）| 具体验收条件 | Assert 伪代码（JUnit 4 风格：assertEquals(expected, actual)）| 优先级(P0/P1/P2) | 测试类型(unit/integration/e2e)
      每条验收标准必须包含 assert 伪代码，不允许写"功能正常"这类模糊表述。

      ### Test Hints
      给 test-plan 生成阶段提供线索：
      - mock 策略（MockK：every { } returns、coEvery { } returns）
      - Flow 测试策略（Turbine：testFlow.test { awaitItem() }）
      - 测试数据约定（边界值的具体数值、特殊字符串等）
      - 测试环境要求（Room in-memory database、TestDispatcher 等）

      ### 明确排除
      列出本需求不包含的内容，防止过度实现。

      ## Delta 操作（修改现有 spec 时）
      - **ADDED**: 新能力
      - **MODIFIED**: 变更行为，必须包含完整更新内容
      - **REMOVED**: 废弃功能，必须包含 Reason 和 Migration
      - **RENAMED**: 仅改名，使用 FROM:/TO: 格式

      ## 生成后必须执行自检，不通过则修改直到通过：
      - [ ] 接口契约完整（输入/输出/类型/校验规则）
      - [ ] 业务规则已枚举并编号（R01, R02...）
      - [ ] 边界条件已穷举（至少包含空值、超长、类型错误）
      - [ ] 验收标准具体可断言（每条含 assert 伪代码）
      - [ ] Test Hints 章节已填写（含 MockK 和 Turbine 策略）
      - [ ] "明确排除"章节已填写
    requires:
      - proposal

  # ===== 3. Spec 审查 =====
  - id: review
    generates: review.md
    description: Spec 质量审查报告
    template: review.md
    instruction: |
      审查 spec 的完整性、可执行性和 L4 就绪度。
      每项检查必须给出 PASS 或 FAIL。

      检查项：
      1. **接口契约**：输入/输出完整？类型明确？校验规则覆盖？
      2. **业务规则**：全部枚举？编号连续？触发条件和处理逻辑清晰？
      3. **边界条件**：穷举？覆盖空值、超长、类型错误、并发？
      4. **验收标准**：可断言？每条含 assert 伪代码（JUnit 4 风格）？能直接转测试用例？
      5. **异常处理**：错误码定义？用户提示明确？处理方式合理？
      6. **明确排除**：列出了不做的事？没有模糊地带？
      7. **场景覆盖**：每个需求至少一个 WHEN/THEN 场景？
      8. **Test Hints**：MockK mock 策略和 Turbine Flow 测试策略已填写？

      审查结论只有两种：
      - **PASS**：spec 可以进入编码阶段
      - **FAIL**：必须给出具体修改建议和对应的 spec 章节编号

      FAIL 时按严重程度排序：🔴 阻塞（必须修复）/ 🟡 建议（可选优化）
    requires:
      - specs

  # ===== 4. 技术设计 =====
  - id: design
    generates: design.md
    description: 技术设计文档
    template: design.md
    instruction: |
      创建技术设计文档，说明 HOW。

      章节：
      - **Context**：背景、当前状态、约束、利益相关者
      - **Goals / Non-Goals**：设计目标和排除范围
      - **Decisions**：关键技术选择及理由（为什么选 X 不选 Y？替代方案？）
      - **Risks / Trade-offs**：已知风险和缓解措施
      - **Migration Plan**：部署步骤、回滚策略

      聚焦架构和方法，不要逐行实现。
    requires:
      - proposal
      - review

  # ===== 5. 实现任务 =====
  - id: tasks
    generates: tasks.md
    description: 实现任务清单
    template: tasks.md
    instruction: |
      创建实现任务清单。

      严格遵循 checkbox 格式（apply 阶段跟踪进度用）。

      规则：
      - 用 ## 编号标题分组
      - 每个任务：`- [ ] X.Y 任务描述 [Rxx]`
      - 关联 spec 需求编号
      - 按依赖排序

      必须包含的任务组：
      1. Setup - 模块结构、依赖
      2. Core Implementation - 按 spec 需求实现
      3. Error Handling - 异常处理（对应 spec 边界条件）
      4. Testing - 测试实现（对应 test-plan）
      5. Lint - 运行 ./gradlew lint 并修复
    requires:
      - specs
      - review
      - design

  # ===== 6. 测试计划 =====
  - id: test-plan
    generates: test-plan.md
    description: 从 spec 自动生成的测试计划
    template: test-plan.md
    instruction: |
      根据 spec 的验收标准、边界条件和 Test Hints 生成测试计划。

      必须覆盖：
      1. **验收标准测试**：每个 ACxx 编号至少一个测试用例
      2. **边界值测试**：每个边界场景至少一个测试用例
      3. **异常场景测试**：每个错误码至少一个测试用例
      4. **状态转换测试**：每个状态转换至少一个测试用例（如适用）

      每个测试用例包含：
      - 关联 spec 编号（ACxx / 边界场景 / 错误码）
      - 测试类型：unit / integration / e2e
      - 测试描述：具体输入 + 期望输出
      - Assert 伪代码：JUnit 4 风格（assertEquals、assertTrue 等）
      - 优先级：P0 必须通过 / P1 应该通过

      P0 验收标准必须有 unit test。
      参考 spec 中的 Test Hints 确定 MockK mock 策略和 Turbine Flow 测试策略。
      测试文件放置在 app/src/test/java/com/peng/markdownviewer/ 目录下。
    requires:
      - specs
      - review

# ===== apply 阶段：L4 闭环的核心 =====
apply:
  requires: [tasks, test-plan]
  tracks: tasks.md
  retry:
    max: 3
  timeout: 1800
  on_failure: report
  instruction: |
    你正在执行 L4 级别的全自动闭环流程。不需要人工确认任何步骤。

    ## 第一步：读取所有上下文

    读取以下文件：
    - review.md（spec 审查结果，必须是 PASS 才继续，FAIL 则停止并提示用户修复 spec）
    - specs/ 目录下所有 spec 文件
    - design.md（技术设计）
    - tasks.md（实现任务清单）
    - test-plan.md（测试计划，含测试类型：unit / e2e）

    ## 第二步：按 tasks.md 逐项实现

    严格按照 tasks.md 中的顺序实现，每个任务完成后标记 `- [x]`。

    实现规则：
    - 严格遵循 spec 的接口契约（输入/输出/类型/校验规则）
    - 严格遵循 spec 的业务规则（R01, R02...）
    - 严格遵循 spec 的异常处理（错误码、用户提示）
    - 使用项目已有工具和类（FileRepository、MarkdownViewModel 等），不重复造轮子
    - 使用 Kotlin 标准包导入
    - 不得实现 Out of Scope 中列出的内容

    ## 第三步：Lint 检查

    实现完成后立即执行，有错误自动修复：
    ```bash
    ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew lint
    ```

    ## 第四步：按 test-plan.md 执行测试

    根据 test-plan.md 中的测试类型分两条路：

    ### 路径 A：纯逻辑模块（unit test）

    生成 JUnit 4 测试文件（放在 app/src/test/java/com/peng/markdownviewer/ 目录），使用 MockK mock 和 Turbine 测试 Flow，执行：
    ```bash
    ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test
    ```

    自动修复循环（最多 3 轮）：
    1. 分析失败原因，定位到 spec 编号（ACxx / Rxx）
    2. 修复代码（不修改测试）
    3. 重新运行**全量**测试（避免引入回归）
    4. 全部通过 → 输出闭环报告；仍失败 → 进入下一轮

    3 轮后仍失败：停止，输出失败报告，等待人工介入。

    ### 路径 B：UI/功能模块（e2e 设备测试）

    按 test-plan.md 中的 e2e 测试步骤，生成**设备测试检查清单**，供人工验收使用：

    ```markdown
    ## E2E 设备测试清单（test-plan.md → AC 对照）

    ### 前置条件
    - 设备：Android（包名 com.peng.markdownviewer）
    - APK 已安装（app/build/outputs/apk/debug/app-debug.apk）

    ### 测试用例
    | 编号 | 操作步骤 | 预期结果 | 关联 AC |
    |------|----------|----------|---------|
    | T01 | 1. ... 2. ... | 显示 ... | AC01 |

    ### 验证方法
    - UI 截图对比
    - 日志验证（adb logcat | grep <TAG>）
    ```

    ## 第五步：输出闭环报告（closure-report.md）

    输出到当前 change 目录下的 closure-report.md。

    ```markdown
    # L4 闭环报告

    ## 基本信息
    - 需求名称：
    - Change ID：
    - 开始时间：
    - 结束时间：
    - 最终结果：✅ 成功 / ⏳ 待设备验收 / ❌ 失败（需人工介入）

    ## 实现结果
    | 文件 | 说明 | 关联需求 |
    |------|------|----------|

    ## 任务完成情况
    完成数/总数：X/Y

    ## 测试结果

    ### Unit Tests（如有）
    | 测试 | 类型 | 关联 AC | 结果 |
    |------|------|---------|------|
    通过数/总数：X/Y

    ### E2E 设备测试（如有）
    → 见附带的「E2E 设备测试清单」，人工验收后填写结果

    ## Spec 对照
    | 需求编号 | 需求名称 | 实现状态 | 测试状态 |
    |----------|----------|----------|----------|

    ## 自动修复记录（如有）
    | 轮次 | 失败原因 | 修复措施 | 结果 |
    |------|----------|----------|------|

    ## 人工关注事项
    <!-- spec 不明确的地方、偏离设计的决策、需要确认的边界 -->
    ```

    ## 约束
    - 全程不中断，不需要人工确认（unit test 路径）
    - 修复 unit test 失败时只改代码，不改测试
    - 遇到 spec 不明确的地方，按最合理的理解实现，在报告中标注
    - 不得实现 spec 中 Out of Scope 的内容
    - 每轮修复后跑全量 `./gradlew test`，不只跑失败用例
    - 无论成功还是失败，都输出 closure-report.md
```

### 8.2 templates/proposal.md

```markdown
## Why

<!-- 1-2 句话说清楚问题或机会。解决什么问题？为什么现在做？ -->

## What Changes

<!-- 具体的变更列表。新能力、修改、废弃。标注 **BREAKING** 变更。 -->

## Capabilities

### New Capabilities
<!-- 使用 kebab-case 命名，每个对应 specs/<name>/spec.md -->
- `<name>`: <简要说明>

### Modified Capabilities
<!-- 检查 openspec/specs/ 中的已有 spec 名称 -->
- `<existing-name>`: <什么需求在变更>

## Impact

<!-- 受影响的代码、API、依赖、系统 -->
```

### 8.3 templates/spec.md

```markdown
## meta
<!-- capability 名称、优先级、所属模块、依赖 -->

---

## ADDED Requirements

### Requirement: <!-- 需求名称 -->
<!-- 需求描述，使用 SHALL/MUST -->

#### Scenario: <!-- 场景名称 -->
- **WHEN** <!-- 条件 -->
- **THEN** <!-- 期望结果 -->

---

## Interface Contract

### Input
| 参数 | 类型 | 必填 | 校验规则 | 默认值 |
|------|------|------|----------|--------|

### Output
| 字段 | 类型 | 说明 |
|------|------|------|

### API / Component Interface
<!-- API: method + path + request/response schema -->
<!-- Component: props + state + events -->

---

## Business Rules

| 编号 | 规则 | 触发条件 | 处理逻辑 |
|------|------|----------|----------|

---

## Boundary Conditions & Error Handling

### Boundary Values
| 场景 | 输入 | 期望行为 |
|------|------|----------|

### Error Scenarios
| 错误码 | 场景 | 用户提示 | 处理方式 |
|--------|------|----------|----------|

### State Transitions
<!-- 如有状态机，否则删除本节 -->

---

## Acceptance Criteria

| 编号 | 验收条件 | Assert 伪代码 | 优先级 | 测试类型 |
|------|----------|---------------|--------|----------|
| AC01 | <!-- 具体条件 --> | `assertEquals(expected, actual)` | P0 | unit |

---

## Test Hints

<!-- MockK mock 策略：哪些依赖需要 mock，mock 数据的格式约定 -->
<!-- Turbine Flow 测试策略：StateFlow/SharedFlow 的测试方式 -->
<!-- 测试数据约定：边界值的具体数值、特殊字符串等 -->
<!-- 测试环境要求：Room in-memory database、TestDispatcher 等 -->

---

## Non-functional Requirements
<!-- 性能、安全、兼容性，无则删除 -->

---

## Out of Scope
<!-- 明确不做的事情，防止 AI 过度实现 -->

---

## ✅ Spec Self-Check
- [ ] Interface contract complete (input/output/types/validation)
- [ ] Business rules enumerated and numbered (R01, R02...)
- [ ] Boundary conditions covered (null, overflow, type mismatch at minimum)
- [ ] Acceptance criteria are specific and testable (each has assert pseudocode)
- [ ] Test Hints filled in (MockK strategy + Turbine strategy + test data)
- [ ] Out of scope items listed
```

### 8.4 templates/review.md

```markdown
# Spec Review Report

## Result
<!-- PASS / FAIL -->

---

## Checklist

### 1. Interface Contract
<!-- PASS/FAIL + 说明 -->

### 2. Business Rules
<!-- PASS/FAIL + 说明 -->

### 3. Boundary Conditions
<!-- PASS/FAIL + 说明 -->

### 4. Acceptance Criteria
<!-- PASS/FAIL + 说明（每条是否有 assert 伪代码？） -->

### 5. Error Handling
<!-- PASS/FAIL + 说明 -->

### 6. Out of Scope
<!-- PASS/FAIL + 说明 -->

### 7. Scenario Coverage
<!-- PASS/FAIL + 说明 -->

### 8. Test Hints
<!-- PASS/FAIL + 说明（MockK 和 Turbine 策略是否填写？） -->

---

## Issues

<!-- 🔴 阻塞（必须修复）：
  - [spec 章节编号] 问题描述 → 具体修改建议

🟡 建议（可选优化）：
  - [spec 章节编号] 问题描述 → 具体修改建议 -->
```

### 8.5 templates/design.md

```markdown
## Context

<!-- 背景、当前状态、约束 -->

## Goals / Non-Goals

**Goals:**

**Non-Goals:**

## Decisions

<!-- 关键技术选择及理由：为什么选 X 不选 Y？有哪些替代方案？ -->

## Risks / Trade-offs

<!-- [风险] → [缓解措施] -->

## Migration Plan

<!-- 部署步骤、回滚策略 -->
```

### 8.6 templates/tasks.md

```markdown
## 1. Setup

- [ ] 1.1 <!-- 任务描述 --> [Rxx]

## 2. Core Implementation

- [ ] 2.1 <!-- 任务描述 --> [Rxx, Rxx]

## 3. Error Handling

- [ ] 3.1 <!-- 异常处理任务 --> [Rxx]

## 4. Testing

- [ ] 4.1 <!-- 测试任务 --> [ACxx]
- [ ] 4.2 <!-- 测试任务 --> [ACxx]

## 5. Lint

- [ ] 5.1 运行 ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew lint 并修复所有错误
```

### 8.7 templates/test-plan.md

```markdown
## Acceptance Criteria Tests

| AC | Test Case | Type | Priority | Assert |
|----|-----------|------|----------|--------|

## Boundary Value Tests

| Scenario | Test Case | Type | Expected | Assert |
|----------|-----------|------|----------|--------|

## Error Scenario Tests

| Error Code | Test Case | Type | Expected | Assert |
|------------|-----------|------|----------|--------|

## State Transition Tests

| Transition | Test Case | Type | Expected | Assert |
|------------|-----------|------|----------|--------|
```

### 8.8 .claude/commands/l4.md

```markdown
Execute the full L4 pipeline for: $ARGUMENTS

## 上下文

- 项目：MarkDownApp（Android Markdown 查看器），Kotlin + Jetpack Compose + Material 3
- Schema：使用 openspec/schemas/l4-pipeline/schema.yaml（per-change 覆盖，不修改 config.yaml）
- 测试命令：ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test（JUnit 4 + MockK + Turbine）
- 测试目录：app/src/test/java/com/peng/markdownviewer/
- Lint 命令：ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew lint
- 代码规范：Kotlin 标准包导入、遵循项目现有架构（MVVM、单一模块）

## Step 1: 判断适用性

在开始之前，判断 $ARGUMENTS 描述的需求是否适合 L4：

适合 L4（继续执行）：
- ViewModel 逻辑（MarkdownViewModel、HistoryViewModel、LibraryViewModel、ThemeViewModel）
- Repository 逻辑（FileRepository、HistoryRepository 等）
- Room DAO 操作、数据转换函数
- 工具类、辅助函数
- 有明确的输入输出和业务规则

如果需求是以下类型，告知用户建议用旧模式（/opsx:new 后 /opsx:apply）：
- 纯 UI 布局 / 样式调整
- 改动分散在 10+ 个文件
- 快速修复（预计 30 分钟内完成）
- 依赖 Native 能力无法本地测试的场景

## Step 2: Planning

1. 从 $ARGUMENTS 提取 change-name（kebab-case 格式）
2. 创建 change：
   ```bash
   openspec change new "<change-name>" --schema l4-pipeline
   ```
3. 连续生成所有 artifact，使用 `openspec instructions <artifact-id> --change "<change-name>"` 获取每个 artifact 的生成指令：
   - proposal.md（WHY + Impact）
   - specs/**/*.md（接口契约 + 业务规则 Rxx + 验收标准 ACxx + Test Hints + Spec Self-Check）
   - review.md（PASS/FAIL 门控）
   - design.md（HOW，技术设计）
   - tasks.md（关联 Rxx，含 Lint 检查任务）
   - test-plan.md（含测试类型：unit 或 e2e）

4. review.md 门控：
   - PASS → 继续 Step 3
   - FAIL → 停止，列出所有 🔴 阻塞问题，等待用户修复 spec 后重新运行 /l4

## Step 3: Implementation

review PASS 后立即执行自定义 apply（不使用 /opsx:apply）：

1. 读取全量上下文（review、specs、design、tasks、test-plan）
2. 按 tasks.md 逐项编码，完成后标记 [x]
   - 遵循 spec 接口契约和业务规则
   - 使用项目已有工具和类
   - Kotlin 标准包导入
3. Lint 检查，自动修复：
   ```bash
   ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew lint
   ```
4. 根据 test-plan.md 的测试类型执行测试：
   - unit test → 生成 JUnit 4 测试文件到 app/src/test/java/com/peng/markdownviewer/，使用 MockK 和 Turbine，运行 ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test，自动修复（最多 3 轮）
   - e2e → 生成设备测试清单 append 到 closure-report.md，等人工验收
5. 输出 closure-report.md 到 openspec/changes/<change-name>/closure-report.md

## Step 4: 输出报告摘要

closure-report.md 生成后，向用户展示：
- 实现了哪些文件
- Unit test 通过情况（如有）
- E2E 清单路径（如有），提示用户进行设备验收

## Error Handling

| 情况 | 处理方式 |
|------|---------|
| openspec change new 失败 | 停止，显示 CLI 错误信息 |
| review FAIL | 停止，列出 🔴 问题，等用户修复 spec |
| Lint 3次仍失败 | 停止，列出具体 Lint 错误，等用户介入 |
| unit test 3轮修复后仍失败 | 输出失败原因（定位到 ACxx/Rxx），等用户介入 |
| 超时（30分钟指南） | 输出已完成部分的 closure-report.md，标注未完成项 |

## Rules
- 不在步骤之间停下来询问确认
- 修复 unit test 失败时只改实现代码，不改测试文件
- 遇到 spec 不明确的地方，按最合理的理解实现，在 closure-report.md 中标注
- 不得实现 Out of Scope 的内容
- 每轮修复后跑全量 ANDROID_HOME=/Users/peng/Library/Android/sdk ./gradlew test
- 无论成功还是失败，都输出 closure-report.md
```

---

## 九、技术适配总结

| 环节 | 参考文档（RN） | 本项目（Android） |
|---|---|---|
| 测试命令 | `yarn local-test` | `ANDROID_HOME=... ./gradlew test` |
| 测试框架 | Jest | JUnit 4 + MockK + Turbine |
| 测试目录 | `__tests__/` | `app/src/test/java/com/peng/markdownviewer/` |
| Assert 格式 | `expect(x).toBe(y)` | `assertEquals(expected, actual)` |
| Mock 格式 | Jest `jest.mock()` | MockK `every { } returns`、`coEvery { } returns` |
| Flow 测试 | N/A | Turbine `testFlow.test { awaitItem() }` |
| Lint 命令 | `python3 lint_check.py` | `./gradlew lint` |
| 导入规范 | `&/` `~/` 绝对路径 | Kotlin 标准包导入 |
| 设备测试 | e2e（截图 + 日志） | Android 设备手动验证 |
| 产出语言 | 中文 | 中文 |
| CLI 关系 | /opsx:propose + /opsx:apply | Planning 用 OpenSpec CLI，Implementation 自定义闭环 |
| Change 归档 | N/A | 使用现有 /opsx:archive |
