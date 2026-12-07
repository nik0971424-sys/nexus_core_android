package com.nexus.os.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NexusStorage(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE pinned_apps (package_name TEXT PRIMARY KEY NOT NULL, position INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE quick_notes (id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, done INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE ai_messages (id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, content TEXT NOT NULL, model TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS quick_notes (id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL, done INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS ai_messages (id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, content TEXT NOT NULL, model TEXT NOT NULL, created_at INTEGER NOT NULL)")
        }
    }

    fun pinnedPackages(): List<String> = readableDatabase.query(
        "pinned_apps", arrayOf("package_name"), null, null, null, null, "position ASC"
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(cursor.getString(0))
        }
    }

    fun setPinned(packageName: String, pinned: Boolean) {
        val db = writableDatabase
        if (pinned) {
            val values = ContentValues().apply {
                put("package_name", packageName)
                put("position", pinnedPackages().size)
            }
            db.insertWithOnConflict("pinned_apps", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        } else {
            db.delete("pinned_apps", "package_name = ?", arrayOf(packageName))
        }
    }

    fun notes(): List<QuickNote> = readableDatabase.query(
        "quick_notes", arrayOf("id", "text", "done", "created_at"), null, null, null, null, "created_at DESC"
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(QuickNote(cursor.getLong(0), cursor.getString(1), cursor.getInt(2) != 0, cursor.getLong(3)))
            }
        }
    }

    fun addNote(text: String) {
        writableDatabase.insert("quick_notes", null, ContentValues().apply {
            put("text", text)
            put("done", 0)
            put("created_at", System.currentTimeMillis())
        })
    }

    fun setNoteDone(id: Long, done: Boolean) {
        writableDatabase.update("quick_notes", ContentValues().apply { put("done", if (done) 1 else 0) }, "id = ?", arrayOf(id.toString()))
    }

    fun deleteNote(id: Long) {
        writableDatabase.delete("quick_notes", "id = ?", arrayOf(id.toString()))
    }

    fun aiMessages(): List<AiStoredMessage> = readableDatabase.query(
        "ai_messages", arrayOf("id", "role", "content", "model", "created_at"), null, null, null, null, "created_at ASC, id ASC"
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(AiStoredMessage(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3), cursor.getLong(4)))
            }
        }
    }

    fun addAiMessage(role: String, content: String, model: String) {
        writableDatabase.insert("ai_messages", null, ContentValues().apply {
            put("role", role)
            put("content", content)
            put("model", model)
            put("created_at", System.currentTimeMillis())
        })
    }

    fun clearAiMessages() {
        writableDatabase.delete("ai_messages", null, null)
    }

    companion object {
        private const val DATABASE_NAME = "nexus.db"
        private const val DATABASE_VERSION = 2
    }
}

data class QuickNote(val id: Long, val text: String, val done: Boolean, val createdAt: Long)

data class AiStoredMessage(val id: Long, val role: String, val content: String, val model: String, val createdAt: Long)
