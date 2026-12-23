# AI 拍照错题本 · 项目开发计划

## 1. 项目概述

| 项 | 内容 |
|---|---|
| 项目名称 | 错题拍拍（可自定） |
| 一句话定位 | 拍照即录入，AI 自动整理知识点和解析，遗忘曲线自动安排复习的智能错题本 |
| 团队 | 3 人，原生 Android（Android Studio） |

### 创新点（答辩用）

1. **拍照即录入**：CameraX 拍照 + ML Kit 端侧 OCR（免费、离线），告别手动抄题。
2. **AI 自动整理**：调用免费大模型 API，自动归类知识点、生成解析，零整理成本。
3. **遗忘曲线复习闭环**：简化版 SM-2 间隔重复算法，根据自评动态安排下次复习时间，WorkManager 每日自动提醒。
4. **端云混合架构**：OCR 在端侧离线完成（省流量、零成本），只把文字发给大模型（只需几 KB 流量）。

## 2. 技术选型（全部免费）

| 层 | 方案 | 说明 |
|---|---|---|
| 语言 | Kotlin（推荐）或 Java | 三人只熟 Java 就用 Java，所有库都支持 |
| UI | XML + ViewBinding + Material 3 | 学习成本低；如课程教过 Compose 也可用 Compose |
| 拍照 | CameraX | 官方库，稳定 |
| OCR | ML Kit Text Recognition（中文） | 完全免费、离线可用 |
| 大模型 | 智谱 GLM-4-Flash（完全免费）/ 通义千问免费额度 / DeepSeek（极低价） | 三选一，接口都是 HTTP + JSON |
| 数据库 | Room | 官方 ORM |
| 后台任务 | WorkManager | 每日检查到期错题并发本地通知 |
| 网络 | Retrofit + Gson | 调大模型 API |
| 图片加载 | Glide | 加载错题图片 |
| 图表 | MPAndroidChart | 开源免费，统计页用 |

建议包结构：`data`（数据库/仓库）、`ocr`（相机与识别）、`ai`（大模型网络层）、`review`（复习算法/提醒）、`ui`（各页面）。

## 3. 功能模块与页面清单

| 页面 | 核心元素 | 负责人 |
|---|---|---|
| 1. 首页 | 今日待复习数、错题总数、掌握度卡片、大号拍照按钮 | C |
| 2. 拍照页 | CameraX 预览、拍摄按钮、相册入口 | A |
| 3. OCR 确认页 | 识别出的文字（可编辑）、重新识别、确认入库 | A |
| 4. 错题详情页 | 题目图片、题干文字、AI 解析、知识点标签、复习按钮 | C |
| 4.5 AI 解析失败兜底 | API 失败时可手动填写知识点/解析 | B |
| 5. 错题列表页 | 搜索框、按科目/知识点筛选、长按删除 | C |
| 6. 复习模式页 | 逐题出题 → 点击显示答案 → 自评（不会/模糊/会） | C（交互）+ B（算法联动） |
| 7. 统计页 | 知识点分布饼图、近 7 天复习量柱状图、掌握度进度 | C |
| 8. 设置页 | API Key 输入与保存、每日提醒时间、科目管理 | C（UI）+ B（存储逻辑） |

## 4. 数据库设计（Room）

### 4.1 错题表 Question

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long（主键自增） | |
| imagePath | String | 图片在应用内部存储的路径 |
| ocrText | String | OCR 识别并经用户确认的题干文字 |
| answer | String | AI 生成的参考答案 |
| analysis | String | AI 生成的解析 |
| knowledgePoints | String | 知识点标签，逗号分隔（如"二次函数,配方法"） |
| subject | String | 科目（如数学、英语） |
| difficulty | Int | 难度 1~5，AI 判断 |
| easeFactor | Float | SM-2 难度因子，初始 2.5 |
| interval | Int | 当前复习间隔（天） |
| repetitions | Int | 连续答对次数 |
| dueDate | Long | 下次应复习日期（时间戳） |
| status | String | 新题 / 学习中 / 已掌握 |
| createdAt | Long | 创建时间 |
| lastReviewedAt | Long | 最近一次复习时间 |

### 4.2 复习记录表 ReviewLog

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long（主键自增） | |
| questionId | Long（外键） | 关联 Question |
| reviewDate | Long | 复习时间 |
| rating | Int | 自评：1=不会，3=模糊，5=会 |

## 5. 核心算法：简化版 SM-2

每次复习后根据自评更新该题的下次复习时间：

```
rating: 1=不会  3=模糊  5=会

如果 rating < 3（答错）:
    repetitions = 0
    interval = 1          // 明天再来
否则:
    // 更新难度因子，越熟练间隔增长越快
    easeFactor = max(1.3, easeFactor + (0.1 - (5 - rating) * (0.08 + (5 - rating) * 0.02)))
    repetitions += 1
    interval = when {
        repetitions == 1 -> 1天
        repetitions == 2 -> 6天
        else -> round(interval * easeFactor)
    }

dueDate = 今天 + interval 天
```

示例（每次都答"会"，rating=5）：第 1 次复习后 1 天 → 第 2 次后 6 天 → 第 3 次后约 15 天 → 越往后间隔越长。
一旦答"不会"，interval 重置为 1，重新开始——这正是"遗忘曲线"的个性化体现。

B 负责实现并用单元测试覆盖：连续答对、连续答错、边界值三种情况。

## 6. AI 解析模块设计

### 6.1 API 选择（三选一）

| 方案 | 费用 | 特点 |
|---|---|---|
| 智谱 GLM-4-Flash | 完全免费 | 推荐，注册即用 |
| 通义千问 qwen-turbo | 有免费额度 | 备选 |
| DeepSeek | 极低价（每百万 token 约 1~2 元） | 效果好，演示用量花费几乎为 0 |

### 6.2 Prompt 模板

```
你是一个错题整理助手。下面是一道题目的文字内容，请整理后严格按 JSON 返回：
{
  "question": "整理后的题干",
  "answer": "参考答案",
  "analysis": "解题思路和详细解析",
  "knowledgePoints": ["知识点1", "知识点2"],
  "difficulty": 3,
  "subject": "数学"
}
只输出 JSON，不要输出任何其他文字。

题目内容：
{ocr_text}
```

### 6.3 异常处理（B 负责）

- 网络失败：Toast 提示 + 重试按钮，重试 2 次仍失败则进入手动填写兜底页。
- 返回不是合法 JSON：用正则截取 `{...}` 部分再解析，仍失败则走兜底。
- API Key 未配置：跳转设置页引导填写。

## 7. 三人分工

> 并行开发的关键：**第 1 周由 B 先定义好数据接口，C 只依赖接口写 UI，不等待实现细节。**

需要第 1 周就敲定的接口（B 主笔，全员过目）：

```kotlin
data class AiAnalysis(
    val question: String, val answer: String, val analysis: String,
    val knowledgePoints: List<String>, val difficulty: Int, val subject: String
)

interface QuestionRepository {
    suspend fun insert(q: Question)
    suspend fun getDueQuestions(today: Long): List<Question>
    suspend fun updateReview(q: Question, rating: Int)
    suspend fun getAll(): List<Question>
}
// A 的 OCR 模块对外只暴露：suspend fun recognize(imagePath: String): String
```

| 成员 | 负责模块 | 具体任务 | 交付物 |
|---|---|---|---|
| **A：相机与识别** | ocr 包 | CameraX 拍照页、相册选图、图片裁剪、ML Kit 中文 OCR、OCR 确认编辑页、图片文件管理（应用内部目录） | 拍照→出文字 的完整流程 |
| **B：数据、算法与 AI** | data / ai / review 包 | Room 建表与 DAO、Repository 封装、Retrofit 网络层、Prompt 调试、JSON 解析与异常兜底、SM-2 算法 + 单元测试、WorkManager 每日提醒与通知渠道、设置数据存储 | 存储层 + AI 链路 + 复习算法 |
| **C：UI 与统计** | ui 包 | 首页、错题列表（搜索/筛选/删除）、详情页、复习模式页交互、统计页（MPAndroidChart）、设置页 UI、整体视觉风格与图标 | 全部页面及交互 |

集成点：A 的 OCR 产出文本 → B 的 AI 模块解析 → B 存库 → C 的列表/详情展示。第 3 周集中联调。

## 8. 开发计划（5 周，可按截止日期伸缩）

### 第 1 周：环境与骨架

- 全员：Android Studio 环境与真机/模拟器调试跑通、建 Git 仓库、确定包名、引入全部依赖。
- A：跑通 CameraX 官方 Demo，拍照并保存到应用目录。
- B：Room 三张表 + DAO 增删改查单元测试通过；申请 API Key 并用浏览器插件（如 Postman 网页版）调通一次 API。
- C：底部导航 + 首页骨架（数据卡片先占位）、确定配色与 UI 风格。
- **周末验收**：App 能编译运行；拍照能存图；数据库能读写；API 能返回结果。

### 第 2 周：核心链路

- A：相册导入 + ML Kit 中文 OCR（图片→文字）；OCR 确认编辑页。
- B：Retrofit 封装 API 调用，Prompt 调到稳定返回 JSON；SM-2 算法实现 + 单元测试通过。
- C：错题列表页、详情页（先用假数据）；设置页（API Key 输入保存）。
- **周末验收**：拍照能出文字；输入文本能返回知识点+解析；算法测试全绿。

### 第 3 周：联调入库

- A+B：OCR 确认 → 调 AI → 解析结果存入 Room，全流程打通。
- B：WorkManager 每日检查到期题并发本地通知，点击通知跳转复习页。
- C：列表/详情从假数据切换为真实数据；复习模式页 UI（出题→显示答案→自评按钮）。
- **周末验收**：一道错题从拍照到出现在列表全程无崩溃；到期题能收到通知。

### 第 4 周：复习闭环与统计

- 全员：复习模式完整闭环（出题→自评→SM-2 更新→状态与列表刷新）。
- C：统计页（知识点饼图、近 7 天复习量柱状图、掌握度进度条）。
- A：体验优化（识别中 loading、失败重试、图片裁剪）。
- B：边界处理（API 失败手动兜底页、通知权限引导、空数据状态）。
- **周末验收**：连续多日复习后间隔正确变化；统计图表数据正确。

### 第 5 周：打磨与答辩

- 全员：修 Bug、补空状态/异常提示、启动页与图标、打 release APK。
- 准备 15~20 道真实错题作为演示数据（提前录好/拍好）。
- 制作答辩 PPT：背景痛点 → 现场演示 → 架构图 → 创新点 → 三人分工。
- 排练演示脚本（准备 5 分钟和 10 分钟两个版本）。

## 9. Git 协作规范

- 分支：`main`（保持可运行）+ 三人各建功能分支：`feature/camera`（A）、`feature/data-ai`（B）、`feature/ui`（C）。
- 每周五合并到 `main` 并集体跑一遍验收，合并冲突当场解决。
- 提交信息写清楚模块与内容，如 `feat(ocr): 接入中文识别`。
- **API Key 不要提交到 Git**：设置页由用户手动输入，或放在 `local.properties` 中读取。

## 10. 风险与对策

| 风险 | 对策 |
|---|---|
| ML Kit 中文识别准确率不够 | OCR 确认页允许用户手动修改文字后再入库 |
| 大模型 API 失败/额度用尽 | 重试 + 手动填写兜底；可随时切换到另一家免费 API |
| WorkManager 通知在国产 ROM 不触发 | 演示机关闭电池优化/允许自启动；提前在真机验证 |
| 三人代码冲突 | 接口先行 + 每周固定合并节奏 |
| 答辩现场网络不稳 | 提前在演示机里录好 AI 解析过程视频作为备份 |

## 11. 答辩演示建议（5 分钟脚本）

1. 痛点引入（30 秒）：整理错题太费时间，复习没有计划。
2. 现场演示（2 分钟）：拍一道错题 → OCR 出文字 → AI 秒出知识点和解析 → 自动进入今日复习。
3. 复习闭环（1 分钟）：自评后展示下次复习时间变化；展示统计页的学习数据。
4. 架构与创新点（1 分钟）：端侧 OCR + 云端大模型混合架构图，突出"免费、离线识别、个性化复习"。
5. 收尾（30 秒）：三人分工与收获。
