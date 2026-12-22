package com.techstore.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.techstore.core.security.DatabaseKeyStore
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Base local cifrada con SQLCipher (docs/02 §4). */
@Database(entities = [ProfileEntity::class, BranchEntity::class], version = 1)
abstract class TechstoreDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao

    companion object {
        internal const val NAME = "techstore.db"

        /** Usa el disco: no llamarla en el hilo principal. Lanza [java.io.IOException] si no puede guardar la clave. */
        fun open(
            context: Context,
            keys: DatabaseKeyStore,
        ): TechstoreDatabase {
            System.loadLibrary("sqlcipher")
            val key = keys.read(onCreate = { context.deleteDatabase(NAME) })
            // Entre x'' SQLCipher la usa tal cual: ya es aleatoria y no hace falta derivarla
            val factory = SupportOpenHelperFactory("x'${key.toHexString()}'".toByteArray())
            return Room
                .databaseBuilder(context, TechstoreDatabase::class.java, NAME)
                .openHelperFactory(factory)
                .build()
        }
    }
}
