# AI 错题本（错题拍拍）开发规约

| 项 | 内容 |
|---|---|
| 项目名称 | 错题拍拍（AI 拍照错题本） |
| 开发语言 | Kotlin |
| 适用范围 | 全部 Kotlin 源码、资源、Gradle 配置与 Git 提交 |
| 团队分工 | A：`ocr` 包（相机与识别）；B：`data` / `ai` / `review` 包（数据、算法与 AI）；C：`ui` 包（UI 与统计） |
| 文档版本 | v1.0（2026-12-16） |

## 1. 目的

三人并行开发同一个工程，本规约统一三类问题，降低联调和合并成本：

1. **代码放哪里**：工程结构与模块边界（第 3 节）；
2. **代码怎么写**：命名、风格与异常处理（第 4~8 节）；
3. **代码怎么合**：Git 分支与提交规范（第 12 节）。

所有人提交前按第 13 节自检清单检查；每周五合并时按本规约评审。

## 2. 技术栈与依赖管理

| 层 | 方案 |
|---|---|
| 语言 | Kotlin |
| UI | XML + ViewBinding + Material 3 |
| 拍照 | CameraX |
| OCR | ML Kit Text Recognition（中文） |
| 大模型 | 智谱 GLM-4-Flash（免费）/ 备选通义千问、DeepSeek |
| 数据库 | Room |
| 后台任务 | WorkManager |
| 网络 | Retrofit + Gson |
| 图片加载 | Glide |
| 图表 | MPAndroidChart |

**依赖管理规则**

1. 所有依赖版本统一写在 `gradle/libs.versions.toml`（版本目录），禁止在模块 `build.gradle.kts` 中写死版本号；
2. 新增依赖必须提前在三人内说明用途，确认后添加；
3. `minSdk` 统一为 26，`targetSdk` / `compileSdk` 统一为团队选定的同一版本。

## 3. 工程结构

### 3.1 包结构

包名（第 1 周定稿后全局替换）：`com.example.cuotiben`

```
com.example.cuotiben
├── data/      数据层：Room 实体、DAO、数据库、Repository
├── ocr/       相机与识别：CameraX、相册选图、ML Kit OCR、图片文件管理
├── ai/        大模型网络层：Retrofit 接口、Prompt、JSON 解析与兜底
├── review/    复习算法与提醒：SM-2 算法、WorkManager、通知渠道
└── ui/        页面：各页面的 Activity / Fragment / Adapter
```

### 3.2 依赖方向（强制）

- `ui` 可以依赖 `data`、`ocr`、`ai`、`review`；
- `ocr`、`ai`、`review` 可以依赖 `data`；三者之间互不依赖；
- `data` 不依赖任何业务包，只依赖 AndroidX 与 Room。

违反依赖方向的代码不允许合并。跨模块调用只能通过对方暴露的接口，禁止直接使用对方内部类。

### 3.3 文件放置

- 新类按职责归入对应包，不确定放哪时在群里确认，不允许随手新建顶层包；
- 一个文件只放一个顶层类（紧密相关的小型数据类除外）；
- 布局、图片、字符串等资源放入对应 `res` 目录，命名见 4.2。

## 4. 命名规范

### 4.1 代码命名

| 对象 | 规则 | 示例 |
|---|---|---|
| 包 | 全小写、单个词 | `ocr`、`review` |
| 类 / 接口 | 大驼峰，后缀体现职责 | `HomeActivity`、`QuestionRepository`、`Sm2Scheduler`、`QuestionDao` |
| 方法 | 小驼峰，动词开头 | `recognizeText()`、`loadDueQuestions()` |
| 变量 / 属性 | 小驼峰 | `dueCount`、`questionList` |
| 常量 | 全大写下划线 | `DEFAULT_EASE_FACTOR`、`MAX_RETRY_COUNT` |
| Room 实体 | 名词 | `Question`、`ReviewLog`、`Subject` |
| 测试类 | 被测类名 + `Test` | `Sm2SchedulerTest` |

### 4.2 资源命名

| 类型 | 规则 | 示例 |
|---|---|---|
| 布局 | 页面类型_名称 | `activity_home.xml`、`fragment_review.xml`、`item_question.xml`、`dialog_delete_confirm.xml` |
| 控件 id | 控件类型缩写_语义 | `tv_due_count`、`btn_take_photo`、`iv_question_image`、`et_search` |
| 图标 / 图片 | `ic_` 图标、`img_` 图片 | `ic_camera`、`img_empty_list` |
| 颜色 | 语义命名，禁止使用色值命名 | `color_primary`、`color_text_secondary` |
| 字符串 | 功能前缀 + 语义 | `home_today_due`、`retry_button` |
| 尺寸 | `dimen_` + 语义 | `dimen_spacing_normal` |

### 4.3 数据库命名

- 表名、列名全小写，与实体字段保持一致，`@ColumnInfo` 显式写出列名；
- 数据库名 `cuotiben.db`，版本号从 1 开始递增。

## 5. Kotlin 代码风格

- 遵循 Kotlin 官方编码规范；
- 缩进 4 个空格，行宽不超过 120 字符；
- 优先使用 `val` 与不可变集合；
- 字符串拼接优先使用字符串模板；
- 禁止使用 `!!`，用 `?:`、`let`、`requireNotNull` 等处理可空；
- 公开类与接口写一句 KDoc 说明职责即可；不写解释代码本身的注释；
- 异步统一使用协程 `suspend` + `lifecycleScope` / `viewModelScope`，禁止使用 `GlobalScope`；
- 文件以换行符结尾。

## 6. 架构与模块接口约定

### 6.1 分层

页面（Activity / Fragment）→ Repository → DAO / 外部能力（OCR、AI、SM-2）。页面类只负责视图绑定与事件分发，业务逻辑写入 Repository 或独立类，禁止在 Activity 中直接写数据库、网络或算法逻辑。

### 6.2 模块接口（第 1 周冻结）

并行开发的前提是接口先行，以下接口由 B 主笔、全员过目后冻结：

```kotlin
data class AiAnalysis(
    val question: String,
    val answer: String,
    val analysis: String,
    val knowledgePoints: List<String>,
    val difficulty: Int,
    val subject: String
)

interface QuestionRepository {
    suspend fun insert(q: Question)
    suspend fun getDueQuestions(today: Long): List<Question>
    suspend fun updateReview(q: Question, rating: Int)
    suspend fun getAll(): List<Question>
}
```

A 的 OCR 模块对外只暴露：

```kotlin
suspend fun recognize(imagePath: String): String
```

接口变更规则：需要修改以上接口时，必须三人同意并在当天通知到位，不允许单方面修改。

## 7. 异常处理与日志

### 7.1 异常处理

1. 网络、OCR、文件读写异常在模块内部捕获，向上返回"成功 / 失败"两种结果，页面只处理这两种状态；
2. AI 调用失败：Toast 提示 + 重试按钮，最多重试 2 次，仍失败进入手动填写兜底页；
3. 大模型返回非法 JSON：先用正则截取 `{...}` 再解析，仍失败走兜底页；
4. API Key 未配置：跳转设置页引导填写；
5. 禁止空 `catch` 吞掉异常；禁止在主线程执行网络、数据库、OCR 操作；
6. 用户可见的错误文案一律来自 `strings.xml`。

### 7.2 日志

- 使用 `android.util.Log`，TAG 统一使用类名；
- 禁止打印 API Key、完整请求头等敏感信息；
- release 构建不输出调试日志。

## 8. UI 与资源规范

- 统一使用 Material 3 主题；颜色、尺寸统一定义在 `colors.xml`、`dimens.xml` 和主题中，布局中禁止直接写色值；
- 所有用户可见文案写入 `strings.xml`，布局与代码中禁止硬编码字符串；
- 错题图片统一保存到 `context.filesDir/images/`，文件名 `q_<时间戳>.jpg`；删除错题时同步删除图片文件；
- 页面间距遵循 8dp 栅格；
- 每个页面必须具备 loading、空数据、错误三种状态视图。

## 9. 数据库规范

- 禁止开启 `allowMainThreadQueries()`，数据库读写必须在协程或后台线程执行；
- `ReviewLog.questionId` 建立索引；
- 表结构变更必须 `version + 1` 并编写 `Migration`；开发期可临时使用 `fallbackToDestructiveMigration()`，答辩版本必须替换为正式 `Migration`；
- 删除 Question 时必须在同一事务中删除关联的 ReviewLog，并删除对应图片文件。

## 10. 安全与隐私

- API Key 只通过设置页输入后存入本地（SharedPreferences），或构建时从 `local.properties` 读取；禁止写入代码、`strings.xml` 或提交到 Git；
- `local.properties` 必须加入 `.gitignore`；
- 发送给大模型的内容仅限 OCR 文字，不上传图片；
- 权限最小化：`CAMERA`、`POST_NOTIFICATIONS`（Android 13+）、`INTERNET`；相册选图使用系统 Photo Picker，不申请存储权限。

## 11. 测试规范

- 必须编写单元测试：简化版 SM-2 算法（连续答对、连续答错、边界值）与 DAO 增删改查；
- 测试方法名体现场景，推荐反引号写法：`` fun `连续答对三次后间隔为 1、6、15 天`() ``；
- 算法类（如 `Sm2Scheduler`）不依赖 Android 框架，保证可在本地 JVM 单元测试中运行；
- 提交前执行 `./gradlew testDebugUnitTest` 并保证通过。

## 12. Git 协作规范

### 12.1 分支

| 分支 | 用途 | 负责人 |
|---|---|---|
| `main` | 始终保持可编译运行 | 全员 |
| `feature/camera` | 相机与识别 | A |
| `feature/data-ai` | 数据、算法与 AI | B |
| `feature/ui` | UI 与统计 | C |

### 12.2 提交信息

格式：`type(scope): 描述`

- type：`feat`（新功能）、`fix`（修复）、`refactor`（重构）、`docs`（文档）、`test`（测试）、`chore`（构建/配置）；
- scope：`ocr` / `ai` / `data` / `review` / `ui`；
- 示例：`feat(ocr): 接入 ML Kit 中文识别`、`fix(review): 自评不会后间隔未重置`。

要求：一次提交只做一件事；提交前本地编译通过；禁止提交 API Key 与 `local.properties`。

### 12.3 合并节奏

- 每周五三人各自分支合并到 `main`，全员在场；
- 合并冲突当场解决，合并后按验收标准跑一遍核心流程再散会。

### 12.4 `.gitignore` 必含

`local.properties`、`.gradle/`、`build/`、`*.iml`、`.idea/`、`captures/`、`*.keystore`。

## 13. 提交前自检清单

- [ ] 编译通过，无新增警告
- [ ] 命名符合第 4 节规范
- [ ] 字符串、颜色、尺寸未硬编码
- [ ] API Key 未出现在任何提交文件中
- [ ] 主线程无网络、数据库、OCR 操作
- [ ] 新增或修改页面具备 loading / 空 / 错误状态
- [ ] SM-2 算法或 DAO 改动已补充单元测试
- [ ] 提交信息符合 12.2 格式

## 附录 A：常用提交示例

```text
feat(ocr): 接入 ML Kit 中文识别
feat(ai): 封装大模型 API 与 JSON 兜底解析
feat(review): 实现简化版 SM-2 调度与单元测试
feat(ui): 首页骨架与底部导航
fix(review): 自评不会后间隔未重置
refactor(data): Repository 统一返回结果封装
docs: 补充需求分析文档
chore: 升级 Gradle 版本目录
```

## 附录 B：工程目录示例

```
AI错题本/
├── app/src/main/java/com/example/cuotiben/
│   ├── data/        Question.kt、ReviewLog.kt、Subject.kt、QuestionDao.kt、AppDatabase.kt、QuestionRepository.kt
│   ├── ocr/         CameraActivity.kt、OcrRecognizer.kt、ImageStorage.kt
│   ├── ai/          AiApi.kt、AiService.kt、AiAnalysis.kt、PromptBuilder.kt
│   ├── review/      Sm2Scheduler.kt、ReviewWorker.kt、Notifier.kt
│   └── ui/          home/、camera/、confirm/、detail/、list/、review/、stats/、settings/
├── app/src/main/res/
│   ├── layout/      activity_*.xml、fragment_*.xml、item_*.xml、dialog_*.xml
│   ├── values/      colors.xml、strings.xml、dimens.xml、themes.xml
│   └── drawable/    ic_*.xml
└── gradle/libs.versions.toml
```
