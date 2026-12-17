package com.cuotiben.app.export

import com.cuotiben.app.data.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportServiceTest {

    private fun question(
        subject: String = "数据结构",
        ocrText: String = "题干"
    ) = Question(subject = subject, ocrText = ocrText)

    @Test
    fun `解析 BackupData 包裹格式`() {
        val json = """{"version":1,"questions":[{"subject":"数据结构","ocrText":"abc","questionType":"简答题"}]}"""
        val parsed = ExportService.parseBackup(json)
        assertEquals(1, parsed?.size)
        assertEquals("abc", parsed?.first()?.ocrText)
        assertEquals("简答题", parsed?.first()?.questionType)
    }

    @Test
    fun `旧备份缺少题型字段时默认为选择题`() {
        val json = """{"version":1,"questions":[{"subject":"数据结构","ocrText":"abc"}]}"""
        val parsed = ExportService.parseBackup(json)
        assertEquals(Question.TYPE_CHOICE, parsed?.first()?.questionType)
    }

    @Test
    fun `解析旧版裸数组格式`() {
        val json = """[{"subject":"网络","ocrText":"xyz"}]"""
        val parsed = ExportService.parseBackup(json)
        assertEquals(1, parsed?.size)
        assertEquals("网络", parsed?.first()?.subject)
    }

    @Test
    fun `非法内容解析失败返回 null`() {
        assertNull(ExportService.parseBackup("这不是备份文件"))
        assertNull(ExportService.parseBackup(""))
    }

    @Test
    fun `去重剔除与已有错题科目题干相同的条目`() {
        val existing = listOf(question("数据结构", " 先序遍历 "))
        val incoming = listOf(
            question("数据结构", "先序遍历"),
            question("数据结构", "后序遍历"),
            question("操作系统", "先序遍历")
        )
        val result = ExportService.dedupeNew(existing, incoming)
        assertEquals(2, result.size)
        assertEquals(listOf("后序遍历", "先序遍历"), result.map { it.ocrText })
    }

    @Test
    fun `去重剔除同批次内的重复条目`() {
        val incoming = listOf(
            question("数据结构", "A题"),
            question("数据结构", "A题"),
            question("数据结构", "B题")
        )
        val result = ExportService.dedupeNew(emptyList(), incoming)
        assertEquals(2, result.size)
    }

    @Test
    fun `题干为空的条目不做判重原样保留`() {
        val incoming = listOf(question("数据结构", ""), question("数据结构", ""))
        val result = ExportService.dedupeNew(emptyList(), incoming)
        assertEquals(2, result.size)
    }
}
