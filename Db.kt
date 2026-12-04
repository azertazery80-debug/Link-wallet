package com.sigmastudio.linkwallet

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Link(val id: Long, val url: String, val source: String, val createdAt: Long)

class Db(ctx: Context) : SQLiteOpenHelper(ctx.applicationContext, "links.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE links(id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "url TEXT UNIQUE NOT NULL, source TEXT NOT NULL, created_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    /** يرجع false إذا كان الرابط محفوظاً مسبقاً. */
    fun add(url: String): Boolean {
        val v = ContentValues().apply {
            put("url", url)
            put("source", SourceDetector.detect(url))
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertWithOnConflict("links", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1L
    }

    fun all(source: String?): List<Link> {
        val out = mutableListOf<Link>()
        val c = readableDatabase.query(
            "links", arrayOf("id", "url", "source", "created_at"),
            if (source != null) "source=?" else null,
            if (source != null) arrayOf(source) else null,
            null, null, "id DESC"
        )
        c.use { while (it.moveToNext()) out.add(Link(it.getLong(0), it.getString(1), it.getString(2), it.getLong(3))) }
        return out
    }

    fun count(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM links", null).use { it.moveToFirst(); it.getInt(0) }

    fun sourceCounts(): List<Pair<String, Int>> {
        val out = mutableListOf<Pair<String, Int>>()
        readableDatabase.rawQuery(
            "SELECT source, COUNT(*) FROM links GROUP BY source ORDER BY COUNT(*) DESC", null
        ).use { while (it.moveToNext()) out.add(it.getString(0) to it.getInt(1)) }
        return out
    }

    fun delete(id: Long) {
        writableDatabase.delete("links", "id=?", arrayOf(id.toString()))
    }
}
