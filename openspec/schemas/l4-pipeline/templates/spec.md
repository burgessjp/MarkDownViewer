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
