package com.cuotiben.app.ai

/**
 * 大模型解析结果（并行开发冻结接口，勿单方面修改字段）。
 */
data class AiAnalysis(
    val question: String,
    val answer: String,
    val analysis: String,
    val knowledgePoints: List<String>,
    val difficulty: Int,
    val subject: String
)
