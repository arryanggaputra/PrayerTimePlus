package app.prayertimeplus.com.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

class QuranDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "quran.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_VERSES = "verses"
        const val COLUMN_SURA = "sura"
        const val COLUMN_AYA = "aya"
        const val COLUMN_TEXT_ARABIC = "text_arabic"
        const val COLUMN_TEXT_TRANSLATION = "text_translation"
        const val COLUMN_TRANSLATION_ID = "translation_id"

        private const val CREATE_TABLE_VERSES = """
            CREATE TABLE $TABLE_VERSES (
                $COLUMN_SURA INTEGER,
                $COLUMN_AYA INTEGER,
                $COLUMN_TRANSLATION_ID TEXT,
                $COLUMN_TEXT_ARABIC TEXT,
                $COLUMN_TEXT_TRANSLATION TEXT,
                PRIMARY KEY ($COLUMN_SURA, $COLUMN_AYA, $COLUMN_TRANSLATION_ID)
            )
        """
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_TABLE_VERSES)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_VERSES")
        onCreate(db)
    }

    fun insertVerse(sura: Int, aya: Int, arabic: String, translation: String, translationId: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_SURA, sura)
            put(COLUMN_AYA, aya)
            put(COLUMN_TEXT_ARABIC, arabic)
            put(COLUMN_TEXT_TRANSLATION, translation)
            put(COLUMN_TRANSLATION_ID, translationId)
        }
        db.replace(TABLE_VERSES, null, values) // Replace if exists
    }

    fun getVersesForSurah(sura: Int, translationId: String): List<QuranVerseEntity> {
        val db = readableDatabase
        val verses = mutableListOf<QuranVerseEntity>()
        val selection = "$COLUMN_SURA = ? AND $COLUMN_TRANSLATION_ID = ?"
        val selectionArgs = arrayOf(sura.toString(), translationId)
        val orderBy = "$COLUMN_AYA ASC"

        val cursor = db.query(TABLE_VERSES, null, selection, selectionArgs, null, null, orderBy)
        with(cursor) {
            while (moveToNext()) {
                val aya = getInt(getColumnIndexOrThrow(COLUMN_AYA))
                val arabic = getString(getColumnIndexOrThrow(COLUMN_TEXT_ARABIC))
                val translation = getString(getColumnIndexOrThrow(COLUMN_TEXT_TRANSLATION))
                verses.add(QuranVerseEntity(sura, aya, arabic, translation, translationId))
            }
        }
        cursor.close()
        return verses
    }
    
    fun hasSurah(sura: Int, translationId: String): Boolean {
        val db = readableDatabase
        val selection = "$COLUMN_SURA = ? AND $COLUMN_TRANSLATION_ID = ?"
        val selectionArgs = arrayOf(sura.toString(), translationId)
        val cursor = db.query(TABLE_VERSES, arrayOf("COUNT(*)"), selection, selectionArgs, null, null, null)
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count > 0 // Simplistic check; assumes getting *some* verses means we have it. Ideally check count vs expected.
    }
}

data class QuranVerseEntity(
    val sura: Int,
    val aya: Int,
    val arabicText: String,
    val translationText: String,
    val translationId: String
)
