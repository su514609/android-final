# Gson 反射序列化的模型类：字段名不能混淆（Room 实体兼导出 JSON、AI 请求/响应、备份结构）
-keep class com.cuotiben.app.data.Question { *; }
-keep class com.cuotiben.app.data.Subject { *; }
-keep class com.cuotiben.app.data.ReviewLog { *; }
-keep class com.cuotiben.app.data.KnowledgePoint { *; }
-keep class com.cuotiben.app.data.QuestionKnowledgePointCrossRef { *; }
-keep class com.cuotiben.app.export.ExportService$BackupData { *; }
-keep class com.cuotiben.app.ai.ChatRequest { *; }
-keep class com.cuotiben.app.ai.ChatMessage { *; }
-keep class com.cuotiben.app.ai.ChatResponse { *; }
-keep class com.cuotiben.app.ai.ChatChoice { *; }
-keep class com.cuotiben.app.ai.ChatMessageDto { *; }
-keep class com.cuotiben.app.ai.ApiError { *; }
-keep class com.cuotiben.app.ai.AiService$AiAnalysisDto { *; }
-keep class com.cuotiben.app.ai.AiService$VariantQuestionDto { *; }
-keep class com.cuotiben.app.ai.VariantQuestion { *; }

# Retrofit/Gson 泛型签名
-keepattributes Signature
