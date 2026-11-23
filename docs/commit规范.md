# Commit 规范

格式（一行标题，按需加 body）：

```
<type>(<scope>): <subject>
```

## 一、type（必填，小写，取一个）

| type | 用途 |
| --- | --- |
| `feat` | 新功能 |
| `fix` | 修复缺陷 |
| `refactor` | 重构（不改行为） |
| `test` | 测试 |
| `docs` | 文档 |
| `style` | 格式（不影响逻辑） |
| `chore` | 杂项（构建脚本以外的小事） |
| `build` | 构建/依赖（仅 init 负责人可改 pom） |
| `ci` | CI 配置 |

## 二、scope（模块名，必填；`docs`/`ci`/`chore` 可省略）

`student` / `course` / `enrollment` / `system` / `init` / `common` / `web` / `db` / `ci` / `docs`

**一个 commit 只允许一个 scope**；混多个模块的改动请拆成多个 commit。

## 三、subject（必填）

- 动词开头，**≤ 50 字**，结尾不加句号；
- 中文或英文都可以，同一条 commit 不要中英混杂。

## 四、body / footer（按需）

- body 写「为什么」，每行 ≤ 72 字，**不要复述 diff**；
- 破坏性改动必须在 footer 写 `BREAKING CHANGE: <说明>`（改表结构、改接口契约都算）；
- 关联 Issue 用 `Closes #12`；
- **不要求任何作者署名行**（含 AI 署名），CI 不检查。

## 五、示例

```
feat(student): 增加按姓名模糊查询与分页
fix(enrollment): 修复选课事务异常未回滚
init: 新增 H2 初始化与启动自检
ci: 加入 gitleaks 与 commitlint 校验
docs(course): 补充课程类型接口说明
```

## 六、禁止

- 空标题；`update`、`修改`、`fix bug`、`test`（只有单词）等无语义信息；
- 一个 commit 同时改两个以上 scope；
- 提交 `.idea/`、`target/`、`backend/db/`、`.env`；
- 标题里出现密码、token、连接串账号。

## 七、强制方式

- 本地：`.githooks/commit-msg`（`git config core.hooksPath .githooks` 后启用）；
- CI：`commitlint` 校验 PR 内全部 commit，不通过即红，禁止合并。