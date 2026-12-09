package app.prayertimeplus.com.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

class QuranDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "quran.db"
        private const val DATABASE_VERSION = 2

        const val TABLE_VERSES = "verses"
        const val COLUMN_SURA = "sura"
        const val COLUMN_AYA = "aya"
        const val COLUMN_TEXT_ARABIC = "text_arabic"
        const val COLUMN_TEXT_TRANSLATION = "text_translation"
        const val COLUMN_TRANSLATION_ID = "translation_id"
        const val COLUMN_FOOTNOTES = "footnotes"

        const val TABLE_TRANSLATIONS = "translations"
        const val COLUMN_ID = "id"
        const val COLUMN_LANGUAGE = "language"
        const val COLUMN_NAME = "name"
        const val COLUMN_TRANSLATOR = "translator"
        const val COLUMN_NAME_IN_LANGUAGE = "name_in_language"
        const val COLUMN_SOURCE = "source"
        const val COLUMN_IS_DOWNLOADED = "is_downloaded"

        private const val CREATE_TABLE_VERSES = """
            CREATE TABLE $TABLE_VERSES (
                $COLUMN_SURA INTEGER,
                $COLUMN_AYA INTEGER,
                $COLUMN_TRANSLATION_ID TEXT,
                $COLUMN_TEXT_ARABIC TEXT,
                $COLUMN_TEXT_TRANSLATION TEXT,
                $COLUMN_FOOTNOTES TEXT,
                PRIMARY KEY ($COLUMN_SURA, $COLUMN_AYA, $COLUMN_TRANSLATION_ID)
            )
        """

        private const val CREATE_TABLE_TRANSLATIONS = """
            CREATE TABLE $TABLE_TRANSLATIONS (
                $COLUMN_ID TEXT PRIMARY KEY,
                $COLUMN_LANGUAGE TEXT,
                $COLUMN_NAME TEXT,
                $COLUMN_TRANSLATOR TEXT,
                $COLUMN_NAME_IN_LANGUAGE TEXT,
                $COLUMN_SOURCE TEXT,
                $COLUMN_IS_DOWNLOADED INTEGER DEFAULT 0
            )
        """
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_TABLE_VERSES)
        db.execSQL(CREATE_TABLE_TRANSLATIONS)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_VERSES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSLATIONS")
        onCreate(db)
    }

    fun insertVerse(sura: Int, aya: Int, arabic: String, translation: String, translationId: String, footnotes: String?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_SURA, sura)
            put(COLUMN_AYA, aya)
            put(COLUMN_TEXT_ARABIC, arabic)
            put(COLUMN_TEXT_TRANSLATION, translation)
            put(COLUMN_TRANSLATION_ID, translationId)
            put(COLUMN_FOOTNOTES, footnotes)
        }
        db.replace(TABLE_VERSES, null, values)
    }

    fun bulkInsertVerses(verses: List<QuranVerseEntity>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (verse in verses) {
                val values = ContentValues().apply {
                    put(COLUMN_SURA, verse.sura)
                    put(COLUMN_AYA, verse.aya)
                    put(COLUMN_TEXT_ARABIC, verse.arabicText)
                    put(COLUMN_TEXT_TRANSLATION, verse.translationText)
                    put(COLUMN_TRANSLATION_ID, verse.translationId)
                    put(COLUMN_FOOTNOTES, verse.footnotes)
                }
                db.replace(TABLE_VERSES, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun insertTranslations(translations: List<app.prayertimeplus.com.network.TranslationItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (item in translations) {
                val values = ContentValues().apply {
                    put(COLUMN_ID, item.id)
                    put(COLUMN_LANGUAGE, item.language)
                    put(COLUMN_NAME, item.name)
                    put(COLUMN_TRANSLATOR, item.translator)
                    put(COLUMN_NAME_IN_LANGUAGE, item.name_in_language)
                    put(COLUMN_SOURCE, item.source)
                    // Don't overwrite is_downloaded if it's already 1
                }
                // Check if already exists to preserve download status
                val existing = getTranslation(item.id)
                if (existing != null) {
                    values.put(COLUMN_IS_DOWNLOADED, if (existing.isDownloaded) 1 else 0)
                }
                db.replace(TABLE_TRANSLATIONS, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getTranslations(): List<app.prayertimeplus.com.network.TranslationItem> {
        val db = readableDatabase
        val list = mutableListOf<app.prayertimeplus.com.network.TranslationItem>()
        val cursor = db.query(TABLE_TRANSLATIONS, null, null, null, null, null, "$COLUMN_LANGUAGE ASC")
        with(cursor) {
            while (moveToNext()) {
                list.add(
                    app.prayertimeplus.com.network.TranslationItem(
                        id = getString(getColumnIndexOrThrow(COLUMN_ID)),
                        language = getString(getColumnIndexOrThrow(COLUMN_LANGUAGE)),
                        name = getString(getColumnIndexOrThrow(COLUMN_NAME)),
                        translator = getString(getColumnIndexOrThrow(COLUMN_TRANSLATOR)),
                        name_in_language = getString(getColumnIndexOrThrow(COLUMN_NAME_IN_LANGUAGE)),
                        source = getString(getColumnIndexOrThrow(COLUMN_SOURCE)),
                        isDownloaded = getInt(getColumnIndexOrThrow(COLUMN_IS_DOWNLOADED)) == 1
                    )
                )
            }
        }
        cursor.close()
        return list
    }

    private fun getTranslation(id: String): app.prayertimeplus.com.network.TranslationItem? {
        val db = readableDatabase
        val cursor = db.query(TABLE_TRANSLATIONS, null, "$COLUMN_ID = ?", arrayOf(id), null, null, null)
        var item: app.prayertimeplus.com.network.TranslationItem? = null
        if (cursor.moveToFirst()) {
            item = app.prayertimeplus.com.network.TranslationItem(
                id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID)),
                language = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LANGUAGE)),
                name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)),
                translator = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TRANSLATOR)),
                name_in_language = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME_IN_LANGUAGE)),
                source = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SOURCE)),
                isDownloaded = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_DOWNLOADED)) == 1
            )
        }
        cursor.close()
        return item
    }

    fun updateDownloadStatus(id: String, isDownloaded: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_IS_DOWNLOADED, if (isDownloaded) 1 else 0)
        }
        db.update(TABLE_TRANSLATIONS, values, "$COLUMN_ID = ?", arrayOf(id))
    }

    fun getVersesForSurah(sura: Int, translationId: String): List<QuranVerseEntity> {
        val db = readableDatabase
        val verses = mutableListOf<QuranVerseEntity>()
        
        val (selection, selectionArgs) = if (sura == -1) {
            "$COLUMN_TRANSLATION_ID = ?" to arrayOf(translationId)
        } else {
            "$COLUMN_SURA = ? AND $COLUMN_TRANSLATION_ID = ?" to arrayOf(sura.toString(), translationId)
        }
        
        val orderBy = "$COLUMN_SURA ASC, $COLUMN_AYA ASC"

        val cursor = db.query(TABLE_VERSES, null, selection, selectionArgs, null, null, orderBy)
        with(cursor) {
            while (moveToNext()) {
                val sNum = getInt(getColumnIndexOrThrow(COLUMN_SURA))
                val aya = getInt(getColumnIndexOrThrow(COLUMN_AYA))
                val arabic = getString(getColumnIndexOrThrow(COLUMN_TEXT_ARABIC))
                val translation = getString(getColumnIndexOrThrow(COLUMN_TEXT_TRANSLATION))
                val footnotes = getString(getColumnIndexOrThrow(COLUMN_FOOTNOTES))
                verses.add(QuranVerseEntity(sNum, aya, arabic, translation, translationId, footnotes))
            }
        }
        cursor.close()
        return verses
    }
    
    fun hasSurah(sura: Int, translationId: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_VERSES WHERE $COLUMN_SURA = ? AND $COLUMN_TRANSLATION_ID = ?", arrayOf(sura.toString(), translationId))
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count > 0 
    }

    fun getTranslationVerseCount(translationId: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_VERSES WHERE $COLUMN_TRANSLATION_ID = ?", arrayOf(translationId))
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count
    }

    fun getVersesCount(): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_VERSES", null)
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        return count
    }

    fun clearVerses() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_VERSES, null, null)
            val values = ContentValues().apply {
                put(COLUMN_IS_DOWNLOADED, 0)
            }
            db.update(TABLE_TRANSLATIONS, values, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

data class QuranVerseEntity(
    val sura: Int,
    val aya: Int,
    val arabicText: String,
    val translationText: String,
    val translationId: String,
    val footnotes: String? = null
)
