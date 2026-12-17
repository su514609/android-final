package com.cuotiben.app.ai

import com.cuotiben.app.data.Question

/** Prompt 模板：要求大模型严格返回 JSON */
object PromptBuilder {

    fun build(ocrText: String): String = """
        你是一个错题整理助手。下面是一道题目的文字内容，请整理后严格按 JSON 返回：
        {
          "question": "整理后的题干",
          "questionType": "题型，只能是 选择题、判断题、简答题 三者之一",
          "answer": "参考答案（判断题只能回答 正确 或 错误）",
          "analysis": "解题思路和详细解析",
          "knowledgePoints": ["知识点1", "知识点2"],
          "difficulty": 3,
          "subject": "数学"
        }
        只输出 JSON，不要输出任何其他文字。

        题目内容：
        $ocrText
    """.trimIndent()

    fun buildVariant(q: Question): String = """
        你是一位出题老师。下面是一道学生做错的题目，请围绕相同知识点出一道难度相近的变式题，题型保持为「${q.questionType}」，严格按 JSON 返回：
        {
          "question": "变式题干",
          "answer": "参考答案（判断题只能回答 正确 或 错误）",
          "analysis": "解题思路和详细解析"
        }

        硬性要求，必须全部满足：
        1. 严禁照抄原题：题干不得与原题相同，也不得只改一两个字、只换一个数字、只把结论反过来，这类变式一律视为不合格。
        2. 必须实质性变化：关键数值、人物/地点/物品、问题情境、设问角度中至少更换两处，读起来应明显是另一道题。
        3. 若题型是选择题，题干末尾必须附带 "A. ... B. ... C. ... D. ..." 四个选项，且选项内容必须随题干一起变化。
        4. 答案与解析必须与新题干完全对应，不得照抄原题解析。
        5. 只输出 JSON，不要输出任何其他文字。

        原题科目：${q.subject}
        原题知识点：${q.knowledgePoints}
        原题题干：
        ${q.ocrText}

        原题答案：${q.answer}
        原题解析：${q.analysis}
    """.trimIndent()
}
