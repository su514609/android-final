package com.cuotiben.app.ai

/** Prompt 模板：要求大模型严格返回 JSON */
object PromptBuilder {

    fun build(ocrText: String): String = """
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
        $ocrText
    """.trimIndent()
}
