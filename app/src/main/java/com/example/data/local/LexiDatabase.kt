package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [DictionaryEntryEntity::class, BlockedRuleEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class LexiDatabase : RoomDatabase() {
  abstract fun dictionaryDao(): DictionaryDao

  abstract fun blockedRuleDao(): BlockedRuleDao

  companion object {
    @Volatile private var INSTANCE: LexiDatabase? = null

    fun getInstance(context: Context): LexiDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                LexiDatabase::class.java,
                "lexiquick_db",
              )
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
