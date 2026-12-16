package com.cuotiben.app.ai

/**
 * 支持的大模型服务商（均走 OpenAI 兼容接口，路径统一为 chat/completions，
 * 差异只在 baseUrl 前缀与模型名）。
 */
enum class AiProvider(val prefValue: String, val baseUrl: String, val model: String) {
    ZHIPU("zhipu", "https://open.bigmodel.cn/api/paas/v4/", "glm-4-flash"),
    DEEPSEEK("deepseek", "https://api.deepseek.com/", "deepseek-chat"),
    QWEN("qwen", "https://dashscope.aliyuncs.com/compatible-mode/v1/", "qwen-plus");

    companion object {
        fun fromPref(value: String): AiProvider =
            entries.firstOrNull { it.prefValue == value } ?: ZHIPU
    }
}
