package com.cuotiben.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Question::class,
        ReviewLog::class,
        Subject::class,
        KnowledgePoint::class,
        QuestionKnowledgePointCrossRef::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao
    abstract fun reviewLogDao(): ReviewLogDao
    abstract fun subjectDao(): SubjectDao
    abstract fun knowledgePointDao(): KnowledgePointDao

    companion object {
        /** v1→v2：新增知识点表与错题-知识点关联表，并用递归 CTE 按逗号拆分回填历史数据 */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `knowledge_point` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_knowledge_point_name` ON `knowledge_point` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `question_kp` (" +
                        "`questionId` INTEGER NOT NULL, `kpId` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`questionId`, `kpId`), " +
                        "FOREIGN KEY(`questionId`) REFERENCES `question`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`kpId`) REFERENCES `knowledge_point`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_question_kp_kpId` ON `question_kp` (`kpId`)"
                )
                db.execSQL(
                    """
                    WITH RECURSIVE split(id, kp, rest) AS (
                        SELECT id, '', knowledgePoints || ',' FROM question
                        UNION ALL
                        SELECT id, TRIM(SUBSTR(rest, 1, INSTR(rest, ',') - 1)), SUBSTR(rest, INSTR(rest, ',') + 1)
                        FROM split WHERE rest <> ''
                    )
                    INSERT OR IGNORE INTO knowledge_point(name)
                    SELECT DISTINCT kp FROM split WHERE kp <> ''
                    """
                )
                db.execSQL(
                    """
                    WITH RECURSIVE split(id, kp, rest) AS (
                        SELECT id, '', knowledgePoints || ',' FROM question
                        UNION ALL
                        SELECT id, TRIM(SUBSTR(rest, 1, INSTR(rest, ',') - 1)), SUBSTR(rest, INSTR(rest, ',') + 1)
                        FROM split WHERE rest <> ''
                    )
                    INSERT OR IGNORE INTO question_kp(questionId, kpId)
                    SELECT DISTINCT s.id, kp.id FROM split s
                    JOIN knowledge_point kp ON kp.name = s.kp
                    WHERE s.kp <> ''
                    """
                )
            }
        }

        /** v2→v3：question 新增题型列，历史数据默认为选择题 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE question ADD COLUMN questionType TEXT NOT NULL DEFAULT '选择题'"
                )
            }
        }
    }
}
