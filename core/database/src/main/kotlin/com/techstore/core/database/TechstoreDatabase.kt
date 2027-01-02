package com.techstore.core.database

import android.content.Context
import android.database.SQLException
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.techstore.core.security.DatabaseKeyStore
import net.zetetic.database.sqlcipher.SQLiteNotADatabaseException
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Base local cifrada con SQLCipher (docs/02 §4). */
@Database(
    entities = [ProfileEntity::class, BranchEntity::class],
    version = 2,
    // Lo guardado sigue ahí al actualizar la app
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class TechstoreDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao

    companion object {
        internal const val NAME = "techstore.db"

        /**
         * Usa el disco: no llamarla en el hilo principal. Lanza [java.io.IOException] si no puede guardar la clave.
         *
         * Si el archivo se dañó o su clave se perdió, empieza una base vacía: la anterior ya no se puede leer.
         */
        fun open(
            context: Context,
            keys: DatabaseKeyStore,
        ): TechstoreDatabase {
            System.loadLibrary("sqlcipher")
            val key = keys.read(onCreate = { context.deleteDatabase(NAME) })
            val database = build(context, key)
            return try {
                database.apply { openHelper.writableDatabase }
            } catch (e: SQLException) {
                database.close()
                if (e !is SQLiteNotADatabaseException) throw e
                context.deleteDatabase(NAME)
                build(context, key)
            }
        }

        /** Primero la clave: sin ella no se puede leer nada, aunque el resto quede a medias. */
        fun delete(
            context: Context,
            keys: DatabaseKeyStore,
        ) {
            keys.delete()
            context.deleteDatabase(NAME)
        }

        private fun build(
            context: Context,
            key: ByteArray,
        ) = Room
            .databaseBuilder(context, TechstoreDatabase::class.java, NAME)
            // Entre x'' SQLCipher usa la clave tal cual: ya es aleatoria y no hace falta derivarla
            .openHelperFactory(SupportOpenHelperFactory("x'${key.toHexString()}'".toByteArray()))
            .build()
    }
}
