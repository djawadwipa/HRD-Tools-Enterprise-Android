package id.djawa.hrdtools.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration4To5Test {
    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var database: SupportSQLiteDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(DB_NAME)
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(DB_NAME)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) = createVersion4Tables(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        database = helper.writableDatabase
    }

    @After
    fun tearDown() {
        helper.close()
        ApplicationProvider.getApplicationContext<Context>().deleteDatabase(DB_NAME)
    }

    @Test
    fun migrationAddsRbacColumnsAndPreservesLegacyUsersAsStaff() {
        database.execSQL(
            "INSERT INTO local_users(displayName,username,role,pinHash,pinSalt,active,failedAttempts,lockedUntil,createdAt,lastLoginAt) " +
                "VALUES ('Legacy Viewer','legacy','VIEWER','hash','salt',1,0,0,1,0)"
        )

        HrdDatabase.MIGRATION_4_5.migrate(database)

        database.query("SELECT role, companyId, participantId, accountType, status FROM local_users WHERE username='legacy'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("COMPANY_HRD", cursor.getString(0))
            assertEquals(1L, cursor.getLong(1))
            assertTrue(cursor.isNull(2))
            assertEquals("STAFF", cursor.getString(3))
            assertEquals("ACTIVE", cursor.getString(4))
        }

        assertTrue(columnNames("participants").contains("companyId"))
        assertTrue(columnNames("assessment_packages").contains("companyId"))
        assertTrue(indexNames("local_users").contains("index_local_users_participantId"))
        assertEquals(1, indexUniqueFlag("local_users", "index_local_users_participantId"))
    }

    private fun createVersion4Tables(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE local_users (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                displayName TEXT NOT NULL,
                username TEXT NOT NULL,
                role TEXT NOT NULL,
                pinHash TEXT NOT NULL,
                pinSalt TEXT NOT NULL,
                active INTEGER NOT NULL,
                failedAttempts INTEGER NOT NULL,
                lockedUntil INTEGER NOT NULL,
                createdAt INTEGER NOT NULL,
                lastLoginAt INTEGER NOT NULL
            )"""
        )
        db.execSQL("CREATE UNIQUE INDEX index_local_users_username ON local_users(username)")
        db.execSQL(
            """CREATE TABLE participants (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                code TEXT NOT NULL,
                name TEXT NOT NULL,
                position TEXT NOT NULL,
                department TEXT NOT NULL,
                batch TEXT NOT NULL,
                email TEXT NOT NULL,
                notes TEXT NOT NULL,
                isDemo INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE assessment_packages (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                description TEXT NOT NULL,
                modules TEXT NOT NULL,
                timeLimitMinutes INTEGER NOT NULL,
                minimumScore INTEGER NOT NULL,
                instructions TEXT NOT NULL,
                active INTEGER NOT NULL,
                createdBy TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )"""
        )
    }

    private fun columnNames(table: String): Set<String> = database.query("PRAGMA table_info(`$table`)").use { cursor ->
        buildSet {
            while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
    }

    private fun indexNames(table: String): Set<String> = database.query("PRAGMA index_list(`$table`)").use { cursor ->
        buildSet {
            while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
        }
    }

    private fun indexUniqueFlag(table: String, index: String): Int = database.query("PRAGMA index_list(`$table`)").use { cursor ->
        val nameColumn = cursor.getColumnIndexOrThrow("name")
        val uniqueColumn = cursor.getColumnIndexOrThrow("unique")
        while (cursor.moveToNext()) {
            if (cursor.getString(nameColumn) == index) return@use cursor.getInt(uniqueColumn)
        }
        -1
    }

    private companion object {
        const val DB_NAME = "migration-4-5-test.db"
    }
}
