package com.example.brewlab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BrewLogEntity::class,
        CoffeeBeanEntity::class,
        GrinderProfileEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class BrewLabDatabase : RoomDatabase() {

    abstract fun brewLabDao(): BrewLabDao

    companion object {
        private const val DATABASE_NAME = "brewlab.db"

        @Volatile
        private var INSTANCE: BrewLabDatabase? = null

        fun getInstance(context: Context): BrewLabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): BrewLabDatabase {
            return Room.databaseBuilder(
                appContext,
                BrewLabDatabase::class.java,
                DATABASE_NAME,
            )
                .addCallback(PrepopulateGrindersCallback)
                .build()
        }

        private object PrepopulateGrindersCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Seed default grinders synchronously so the dropdown works on a fresh offline install.
                db.execSQL(
                    "INSERT INTO grinder_profiles (modelName, micronsPerClick, isSynced) " +
                        "VALUES ('KINGrinder P2', 33, 1), ('Comandante C40', 30, 1), ('1Zpresso K-Ultra', 20, 1)"
                )
            }
        }
    }
}
