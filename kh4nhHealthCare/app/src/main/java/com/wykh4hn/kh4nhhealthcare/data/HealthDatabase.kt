package com.wykh4hn.kh4nhhealthcare.data
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.wykh4hn.kh4nhhealthcare.data.Reading

/**
 * The app's Room database, with one table: readings.
 * Only one instance is ever created (singleton), because opening a database is slow.
 */
@Database(entities = [Reading::class], version = 1, exportSchema = false)
abstract class HealthDatabase : RoomDatabase() {

    abstract fun readingDao(): ReadingDao

    companion object {
        private const val DATABASE_NAME = "health.db"

        // @Volatile: every thread sees the newest value of INSTANCE straight away.
        @Volatile
        private var INSTANCE: HealthDatabase? = null

        /** Returns the single database, creating it on first use. */
        fun getInstance(context: Context): HealthDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HealthDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(SeedCallback)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }

    /** Fills a brand-new database with SampleData. Runs once, when the file is first created. */
    private object SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            for (reading in SampleData.readings(System.currentTimeMillis())) {
                val row = ContentValues()
                row.put("type", reading.type.name)
                row.put("value", reading.value)
                row.put("source", reading.source.name)
                row.put("takenAt", reading.takenAt)
                row.put("note", reading.note)
                db.insert("readings", SQLiteDatabase.CONFLICT_NONE, row)
            }
        }
    }
}