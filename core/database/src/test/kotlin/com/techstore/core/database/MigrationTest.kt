package com.techstore.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @After
    fun clean() {
        context.deleteDatabase(NAME)
    }

    /** La base como la dejó la primera versión de la app, según su esquema guardado. */
    private fun firstVersion() {
        val schema = File("schemas/com.techstore.core.database.TechstoreDatabase/1.json").readText()
        val file = context.getDatabasePath(NAME).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { database ->
            Regex(""""tableName": "(\w+)",\s+"createSql": "(.+)"""").findAll(schema).forEach {
                val (table, sql) = it.destructured
                database.execSQL(sql.replace("\${TABLE_NAME}", table))
            }
            database.execSQL("INSERT INTO profile VALUES ('ana', '1', 'Ana Torres', 1000)")
            database.execSQL("INSERT INTO branch VALUES ('1', 'Miraflores')")
            database.version = 1
        }
    }

    @Test
    fun `CU08_E42 al actualizar la app siguen sus datos, y sus perfiles llegan después`() =
        runTest {
            firstVersion()
            val database = Room.databaseBuilder(context, TechstoreDatabase::class.java, NAME).build()
            try {
                val saved = database.profiles().observe("ana").first()
                val ana = ProfileEntity("ana", "1", "Ana Torres", 1_000, access = null)
                assertEquals(mapOf(ana to listOf(BranchEntity("1", "Miraflores"))), saved)
            } finally {
                database.close()
            }
        }

    private companion object {
        const val NAME = "anterior.db"
    }
}
