package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [BlockedRuleEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class LexiDatabase : RoomDatabase() {
  abstract fun blockedRuleDao(): BlockedRuleDao

  companion object {
    @Volatile private var INSTANCE: LexiDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("DROP TABLE IF EXISTS dictionary_entries")
        }
      }

    fun getInstance(context: Context): LexiDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                LexiDatabase::class.java,
                "lexiquick_db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
