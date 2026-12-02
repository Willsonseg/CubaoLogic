package br.univali.cubaologic.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProgressoFase::class],
    version = 1,
    exportSchema = false
)
abstract class CubaoDatabase : RoomDatabase() {

    abstract fun progressoDao(): ProgressoDao

    companion object {
        @Volatile
        private var INSTANCE: CubaoDatabase? = null

        fun obter(context: Context): CubaoDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    CubaoDatabase::class.java,
                    "cubaologic.db"
                ).build().also { INSTANCE = it }
            }
    }
}
