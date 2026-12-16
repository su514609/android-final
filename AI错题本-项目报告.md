# 错题拍拍 · 项目报告

> 课程设计项目：《J2EE框架与应用》/ Android 应用开发课程
> 团队：3 人协作（原生 Android + Kotlin）
> 关联文档：`docs/AI错题本-项目开发计划.md`、`docs/AI错题本-需求分析文档.md`、`docs/AI错题本-开发规约.md`

## 1. 项目概述

**错题拍拍**是一款"拍照即录入"的智能错题本 Android 应用：

- 学生拍下错题照片，应用在**端侧离线完成 OCR 文字识别**（ML Kit，免费、不耗流量）；
- 识别出的题干经用户确认后，调用**大模型 API（智谱 GLM-4-Flash 免费 / DeepSeek / 通义千问，设置页切换）**自动整理知识点、参考答案与详细解析；
- 错题入库后，由**简化版 SM-2 间隔重复算法**根据每次复习的自评（不会/模糊/会）动态安排下次复习时间，实现遗忘曲线复习闭环；
- WorkManager 每日定时检查到期错题并发送本地通知提醒。

**创新点**：端云混合架构（OCR 端侧离线 + 只把几 KB 文字发给大模型）、AI 零整理成本、个性化复习计划、全链路免费方案。

## 2. 需求实现对照

对照《需求分析文档》的功能需求（FR），实现情况如下：

| 编号 | 功能需求 | 实现情况 |
|---|---|---|
| FR-01 | 拍照录入错题 | ✅ 拍照页（CameraX），拍摄后进入 OCR 确认页 |
| FR-02 | 相册导入错题 | ✅ 系统相册选择器（PickVisualMedia），图片复制到应用内部目录 |
| FR-03 | OCR 识别题目文字 | ✅ ML Kit 中文文字识别（端侧离线），识别结果可编辑 |
| FR-04 | 识别失败重试/手动输入 | ✅ 重新识别按钮；识别失败 Toast 提示，文字框可直接手动输入 |
| FR-05 | AI 自动整理知识点/答案/解析 | ✅ 调用大模型（智谱/DeepSeek/通义千问可切换），Prompt 要求严格 JSON 返回 |
| FR-06 | AI 失败兜底 | ✅ 自动重试 2 次 → 失败弹窗提供"重试 / 手动填写 / 取消" |
| FR-07 | 手动填写错题 | ✅ 兜底页：科目（自动补全）、知识点、答案、解析、难度滑条 |
| FR-08 | 错题存储 | ✅ Room 三张表（question / review_log / subject） |
| FR-09 | 首页数据概览 | ✅ 今日待复习数、错题总数、掌握度进度条 |
| FR-10 | 错题列表与搜索 | ✅ 关键词搜索 + 科目/知识点双筛选 |
| FR-11 | 删除错题 | ✅ 列表长按删除（二次确认，同步删除图片与复习记录） |
| FR-12 | 错题详情 | ✅ 图片、题干、答案、解析、知识点、难度、状态、下次复习时间 |
| FR-13 | 复习模式 | ✅ 逐题出题 → 显示答案 → 自评（不会/模糊/会）→ 下一题 |
| FR-14 | SM-2 复习计划 | ✅ 简化版 SM-2 算法，复习后自动更新下次复习时间与掌握状态 |
| FR-15 | 每日复习提醒 | ✅ WorkManager 周期任务 + 通知渠道，时间可在设置中调整 |
| FR-16 | 统计 | ✅ 知识点分布饼图、近 7 天复习量柱状图、掌握度 |
| FR-17 | API Key 配置 | ✅ 设置页输入保存（SharedPreferences），未配置时引导 |
| FR-18 | 科目管理 | ✅ 设置页新增/删除科目，录入时自动补全 |

## 3. 系统架构

### 3.1 分层架构

```
┌─────────────────────────────────────────────┐
│  UI 层 (ui)                                  │
│  首页/列表/统计/设置(Fragment) + 拍照/确认/兜底/详情/复习(Activity) │
└──────────────┬──────────────────────────────┘
               │ 仅依赖接口
┌──────────────▼──────────────────────────────┐
│  业务模块 (ocr / ai / review)                 │
│  OCR 识别 · AI 解析服务 · SM-2 算法 · 提醒调度   │
└──────────────┬──────────────────────────────┘
               │
┌──────────────▼──────────────────────────────┐
│  数据层 (data)                               │
│  Room(question/review_log/subject) · Repository · Settings │
└─────────────────────────────────────────────┘
```

依赖方向：`ui → ocr/ai/review → data`。UI 层只依赖 `QuestionRepository` 等冻结接口，不直接接触 Room。

### 3.2 技术栈

| 层 | 技术 | 版本 |
|---|---|---|
| 语言 | Kotlin | 2.0.21 |
| 构建 | AGP / Gradle / KSP | 8.7.3 / 8.9 / 2.0.21-1.0.28 |
| UI | XML + ViewBinding + Material 3 | material 1.12.0 |
| 拍照 | CameraX | 1.4.1 |
| OCR | ML Kit Text Recognition（中文） | 16.0.1 |
| 大模型 | 智谱 GLM-4-Flash / DeepSeek / 通义千问（OpenAI 兼容 HTTP 接口，设置页切换，Retrofit + Gson） | retrofit 2.11.0 |
| 数据库 | Room | 2.6.1 |
| 后台任务 | WorkManager | 2.10.0 |
| 图片加载 | Glide | 4.16.0 |
| 图表 | MPAndroidChart | v3.1.0 |
| 异步 | Kotlin 协程 | 1.9.0 |
| 测试 | JUnit | 4.13.2 |

## 4. 数据库设计（Room，cuotiben.db v1）

### 4.1 question 错题表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long 主键自增 | |
| imagePath | String | 应用内部存储图片路径 |
| ocrText | String | 确认后的题干文字 |
| answer / analysis | String | AI 生成的答案 / 解析 |
| knowledgePoints | String | 知识点，逗号分隔 |
| subject | String | 科目 |
| difficulty | Int | 难度 1~5 |
| easeFactor | Float | SM-2 难度因子，初始 2.5，下限 1.3 |
| interval | Int | 当前复习间隔（天） |
| repetitions | Int | 连续答对次数 |
| dueDate | Long | 下次复习时间戳 |
| status | String | 新题 / 学习中 / 已掌握 |
| createdAt / lastReviewedAt | Long | 时间戳 |

### 4.2 review_log 复习记录表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long 主键自增 | |
| questionId | Long（索引） | 关联错题 |
| reviewDate | Long | 复习时间 |
| rating | Int | 自评 1=不会 3=模糊 5=会 |

### 4.3 subject 科目表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | Long 主键自增 | |
| name | String（唯一索引） | 科目名（冲突时 IGNORE） |
| createdAt | Long | 创建时间 |

## 5. 核心模块实现

### 5.1 拍照与 OCR（ocr 包）

- **CameraActivity**：CameraX 预览 + 拍摄，拍摄后跳转 OCR 确认页；相册按钮走系统 Photo Picker。
- **ImageStorage**：图片统一保存到 `filesDir/images/q_<时间戳>.jpg`，相册图片复制进内部目录，删除错题时同步删除。
- **OcrRecognizer**：对外只暴露冻结接口 `suspend fun recognize(imagePath: String): String`，内部用 ML Kit 中文识别器 + 协程封装回调。
- **OcrPreprocessor**：识别前预处理——按 EXIF 摆正方向、最长边降采样至 1600px（缓解摩尔纹）、灰度化 + 直方图对比度拉伸，提升屏幕拍照与低对比度纸张的识别率。
- **OcrConfirmActivity**：识别文字可编辑 → 确认入库 → 调 AI 解析 → 结果对话框确认保存。

### 5.2 AI 解析（ai 包）

- 接口：OpenAI 兼容格式，设置页可切换服务商——智谱 `glm-4-flash`（免费）、DeepSeek `deepseek-chat`、通义千问 `qwen-plus`；`AiProvider` 枚举统一封装 baseUrl 与模型名，Retrofit 实例按服务商缓存。
- **Prompt**：要求严格按 JSON 返回 `{question, answer, analysis, knowledgePoints[], difficulty, subject}`。
- **容错**：① 网络失败自动重试（共 3 次，退避 1s/2s）；② 返回非纯 JSON 时正则截取 `{...}` 再解析；③ 字段缺失用可空 DTO 兜底，难度钳制 1~5；④ 全部失败返回 `AiResult.Failure`（按原因分类），UI 提供重试 / 手动填写，未配 Key 时引导跳设置页。
- **隐私**：只发送 OCR 文字，**绝不发送图片**。

### 5.3 SM-2 间隔重复算法（review 包）

```kotlin
// rating: 1=不会 3=模糊 5=会
if (rating < 3) {                       // 答错
    repetitions = 0; interval = 1       // 明天再来
} else {
    easeFactor = max(1.3, easeFactor + (0.1 - (5-rating)*(0.08 + (5-rating)*0.02)))
    repetitions += 1
    interval = when (repetitions) {
        1 -> 1; 2 -> 6
        else -> round(interval * easeFactor)
    }
}
dueDate = 复习时间 + interval 天
interval >= 21 → 状态 = 已掌握
```

连续答对（rating=5）间隔变化：1 天 → 6 天 → 17 天（round(6×2.8)）→ 逐次拉长；答错立即重置为 1 天。

### 5.4 复习提醒（review 包）

- **ReminderScheduler**：PeriodicWorkRequest（24h 周期）+ initialDelay 对齐用户设定时间，`KEEP` 策略防重复注册。
- **ReviewWorker**：每日检查 `dueDate <= 今日` 的错题数，> 0 则发本地通知，点击直达复习页。
- **Notifier**：Android 13+ 检查 POST_NOTIFICATIONS 权限，通知渠道名"复习提醒"。

## 6. 测试

### 6.1 单元测试（Sm2SchedulerTest，JUnit 4）

| # | 用例 | 预期结果 |
|---|---|---|
| 1 | 连续答对间隔变化 | 1 → 6 → 17 天，repetitions 递增 |
| 2 | 答错重置 | interval=1，repetitions=0，状态回到"学习中" |
| 3 | 模糊评分降低难度因子 | 2.5 → 2.36（降约 0.14） |
| 4 | 难度因子下限 | 不低于 1.3 |
| 5 | 间隔达 21 天判定已掌握 | status=已掌握 |
| 6 | 间隔不足 21 天 | status=学习中 |
| 7 | 非法 rating（2、6） | 抛 IllegalArgumentException |

### 6.2 DAO 仪器测试（QuestionDaoTest，androidTest / 内存数据库）

覆盖开发规约第 11 节"DAO 增删改查"要求，共 6 个用例（需模拟器/真机执行，`assembleDebugAndroidTest` 已保证可编译）：

| # | 用例 | 预期结果 |
|---|---|---|
| 1 | 插入错题后可查询且科目自动入库 | id>0，状态=新题，难度因子 2.5，科目表含"数学" |
| 2 | 到期题目过滤未到期并按到期时间升序排列 | dueDate≤today 的题目按 dueDate 升序返回，dueCount 一致 |
| 3 | 自评"会"更新复习计划并写入复习记录 | repetitions=1、interval=6、dueDate 后移、ReviewLog 新增 1 条 |
| 4 | 删除错题级联删除复习记录 | 题目与关联 ReviewLog 一并删除 |
| 5 | 科目可增删且重名添加被拒绝 | 重复科目返回 false，删除后科目表减少 |
| 6 | 关键词搜索匹配题干与解析且组合筛选生效 | 关键词/科目/知识点筛选结果正确 |

### 6.3 执行与结果

```bash
gradle testDebugUnitTest          # 运行单元测试
gradle assembleDebug              # 打 debug APK
gradle assembleDebugAndroidTest   # 编译 DAO 仪器测试 APK
```

实测结果：**7 个单元测试用例全部通过（tests=7, failures=0, errors=0）**；`assembleDebug` 构建成功，产物 `app-debug.apk`（约 50 MB，含 ML Kit 端侧模型与三架构 native 库）；`assembleDebugAndroidTest` 编译通过，DAO 测试待真机/模拟器执行。

### 6.4 真机手工测试要点

1. 拍照 → OCR 出文字 → 修改文字 → AI 解析 → 保存 → 详情页展示正确；
2. 关闭网络 → AI 解析失败 → 重试 → 手动填写兜底页保存成功；
3. 复习模式连续自评"会"→ 列表"下次复习"日期按 1/6/17 天变化；自评"不会"→ 次日到期；
4. 长按列表删除 → 错题与图片同步删除；
5. 设置提醒时间 → 到点收到通知，点击进入复习页。

## 7. 开发过程与分工

| 成员 | 模块 | 交付物 |
|---|---|---|
| A | 相机与识别（ocr） | 拍照/相册 → OCR 出文字的完整流程 |
| B | 数据、算法与 AI（data/ai/review） | Room 存储、AI 链路与兜底、SM-2 算法 + 单元测试、每日提醒 |
| C | UI 与统计（ui） | 首页、列表、详情、复习、统计、设置全部页面 |

**里程碑**：第 1 周环境与骨架（接口冻结）→ 第 2 周核心链路（OCR、AI、算法）→ 第 3 周联调入库（拍照→列表全流程）→ 第 4 周复习闭环与统计 → 第 5 周打磨与答辩。

**Git 规范**：main 保持可运行，功能分支 `feature/camera`、`feature/data-ai`、`feature/ui` 周合并；提交信息格式 `feat(ocr): 接入中文识别`；API Key 不入库。

## 8. 安全与隐私设计

- API Key 只存 SharedPreferences（`settings` prefs），由用户在设置页输入，**代码中不硬编码、不进 Git**；
- `local.properties`（含 SDK 路径）已加入 .gitignore；
- 图片保存在应用私有目录，不上传任何服务器；发往大模型的只有 OCR 文字；
- Android 13+ 通知权限运行时申请，相机权限按需申请。

## 9. 架构权衡与例外说明

1. **依赖方向整改**：初版 `data → review`（Repository 调用 `review.Sm2Scheduler`）与 `ocr → ui`（CameraActivity 跳转确认页）两处违反规约依赖方向。整改后：`Sm2Scheduler`（纯 Kotlin 算法类）移入 `data` 包，仓库层同包调用；`CameraActivity`（页面类）移入 `ui/camera` 包；通知跳转改用组件名字符串构造 Intent，避免 `review → ui` 反向依赖。整改后依赖矩阵严格满足"ui → ocr/ai/review → data，data 不依赖业务包"。
2. **compileSdk=37 与新 SDK 目录命名**：本机 Android SDK 平台目录为 `android-37.0`（新版命名，package.xml 中 api-level 为 "37.0"），AGP 8.7.3 按 `android-37` 查找且无法解析小数 api-level，已复制为 `android-37` 目录并仅修正副本声明（原目录未改动）。换用 Android Studio 内置 SDK 或升级 AGP 后可移除该副本。
3. **非 ASCII 构建路径**：项目路径含中文（"android期末"）时，JDK 启动器按系统 ANSI 码页解析 Gradle 的 UTF-8 @argfile，单元测试 worker 类路径乱码导致 ClassNotFoundException。`app/build.gradle.kts` 中已做检测：路径含非 ASCII 字符时自动把构建输出重定向到 `C:/Users/Public/cuotiben-build`（ASCII 路径），路径正常的环境不受影响。
4. **仓库镜像**：settings.gradle.kts 将阿里云镜像置于官方仓库之前，国内网络可直接构建；wrapper 分发地址指向腾讯镜像。

## 10. 已知问题与展望

- ML Kit 中文识别对拍照角度/光线敏感，OCR 确认页支持手动修改弥补；
- 国产 ROM（如 MIUI/OriginOS）后台限制可能影响通知，需引导用户开启自启动/关闭电池优化；
- 展望：题目图片可增加裁剪/旋转；科目维度可加入错题统计下钻；支持导出错题本 PDF。

## 附录 A 目录结构

```
android-final/
├── app/src/main/java/com/cuotiben/app/
│   ├── App.kt                    # Application：依赖装配
│   ├── data/                     # Room 实体、DAO、数据库、Repository、SM-2 算法
│   ├── ocr/                      # 图片存储、ML Kit 识别
│   ├── ai/                       # Retrofit、Prompt、解析与兜底
│   ├── review/                   # 日期工具、通知、WorkManager
│   └── ui/                       # 四个主页面 + 拍照/确认/兜底/详情/复习页 + 适配器
├── app/src/test/                 # Sm2SchedulerTest 单元测试
├── app/src/androidTest/          # QuestionDaoTest DAO 仪器测试
├── docs/                         # 开发计划、需求分析、开发规约
└── gradle/                       # wrapper（腾讯镜像分发地址）
```

## 附录 B 构建与运行

1. 环境：JDK 17+、Android SDK（compileSdk 37）、Gradle 8.9（wrapper 自带）；
2. 构建：`gradlew assembleDebug`，产物 `app/build/outputs/apk/debug/app-debug.apk`（若项目路径含中文，构建输出在 `C:/Users/Public/cuotiben-build` 下）；
3. 运行：Android 8.0+ 真机或模拟器，首次使用在"设置"页填入大模型 API Key；
4. 测试：`gradlew testDebugUnitTest`（单元测试）、`gradlew assembleDebugAndroidTest`（DAO 仪器测试，需真机/模拟器执行）。
