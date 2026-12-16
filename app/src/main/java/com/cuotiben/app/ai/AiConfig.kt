package com.cuotiben.app.ai

/** AI 服务所需配置：从设置存储读取，接口化以便单测注入假配置 */
interface AiConfig {
    val apiKey: String
    val provider: String
}
