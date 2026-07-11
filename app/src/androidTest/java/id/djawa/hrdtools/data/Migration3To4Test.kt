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
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Migration3To4Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "migration-3-4-test.db"

    @After
    fun cleanup() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun legacyResultsAndPackagesArePreserved() {
        context.deleteDatabase(dbName)
        val factory = FrameworkSQLiteOpenHelperFactory()
        val v3 = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE participants(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)")
                        db.execSQL("CREATE TABLE assessment_results(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, participantId INTEGER NOT NULL, type TEXT NOT NULL, score REAL NOT NULL, summary TEXT NOT NULL, details TEXT NOT NULL, completedAt INTEGER NOT NULL, isDemo INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX index_assessment_results_participantId ON assessment_results(participantId)")
                        db.execSQL("CREATE INDEX index_assessment_results_type ON assessment_results(type)")
                        db.execSQL("CREATE TABLE assessment_packages(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL, modules TEXT NOT NULL, timeLimitMinutes INTEGER NOT NULL, minimumScore INTEGER NOT NULL, instructions TEXT NOT NULL, active INTEGER NOT NULL, createdBy TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO assessment_results(participantId,type,score,summary,details,completedAt,isDemo) VALUES(1,'MBTI',50,'legacy','legacy',1,0)")
                        db.execSQL("INSERT INTO assessment_packages(name,description,modules,timeLimitMinutes,minimumScore,instructions,active,createdBy,createdAt) VALUES('Legacy','', 'MBTI,DISC,IQ,TYPING',60,0,'',1,'test',1)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        v3.writableDatabase
        v3.close()

        val v4 = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        HrdDatabase.MIGRATION_3_4.migrate(db)
                    }
                }).build()
        )
        val db = v4.writableDatabase
        db.query("SELECT type, isLegacy FROM assessment_results").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("MBTI", cursor.getString(0))
            assertEquals(1, cursor.getInt(1))
        }
        db.query("SELECT modules FROM assessment_packages").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("WP16,WBS4,REASONING,SPEED_ACCURACY", cursor.getString(0))
        }
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='custom_assessment_results'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        v4.close()
    }
}
