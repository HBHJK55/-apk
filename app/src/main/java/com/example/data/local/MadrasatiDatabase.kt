package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ParentAccountEntity::class,
        ChildProfileEntity::class,
        SubjectEntity::class,
        UnitEntity::class,
        LessonEntity::class,
        ActivityEntity::class,
        ActivityCompletionEntity::class,
        QuestionEntity::class,
        ExamBlueprintEntity::class,
        LessonProgressEntity::class,
        ExamAttemptEntity::class,
        ExamAnswerDetailEntity::class,
        SyncQueueEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(MadrasatiConverters::class)
abstract class MadrasatiDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun curriculumDao(): CurriculumDao
    abstract fun examAndProgressDao(): ExamAndProgressDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: MadrasatiDatabase? = null

        fun getInstance(context: Context): MadrasatiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MadrasatiDatabase::class.java,
                    "madrasati_offline_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
