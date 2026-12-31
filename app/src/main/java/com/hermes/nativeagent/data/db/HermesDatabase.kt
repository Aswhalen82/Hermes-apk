package com.hermes.nativeagent.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ChatSession
import com.hermes.nativeagent.data.model.CronJob
import com.hermes.nativeagent.data.model.McpServerConfig
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.ToolTrace
import com.hermes.nativeagent.data.model.UiMessage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class HermesDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        runCatching { db.enableWriteAheadLogging() }
        runCatching { db.setForeignKeyConstraintsEnabled(true) }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE sessions (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                mode TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE messages (
                id TEXT PRIMARY KEY,
                session_id TEXT NOT NULL,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                reasoning TEXT NOT NULL,
                tool_traces_json TEXT NOT NULL,
                model_used TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY (session_id) REFERENCES sessions(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_messages_session ON messages(session_id, created_at)")

        db.execSQL(
            """
            CREATE TABLE providers (
                id TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL,
                priority INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE mcp_servers (
                id TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE cron_jobs (
                id TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE kv_store (
                k TEXT PRIMARY KEY,
                v TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1; future migrations will preserve user data incrementally.
    }

    // --- Sessions ---

    fun listSessions(): List<ChatSession> {
        val result = mutableListOf<ChatSession>()
        readableDatabase.rawQuery(
            "SELECT id, title, created_at, updated_at, mode FROM sessions ORDER BY updated_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                result += ChatSession(
                    id = c.getString(0),
                    title = c.getString(1),
                    createdAt = c.getLong(2),
                    updatedAt = c.getLong(3),
                    mode = runCatching { AgentMode.valueOf(c.getString(4)) }
                        .getOrDefault(AgentMode.LOCAL_AGENT)
                )
            }
        }
        return result
    }

    fun upsertSession(session: ChatSession) {
        val cv = ContentValues().apply {
            put("id", session.id)
            put("title", session.title)
            put("created_at", session.createdAt)
            put("updated_at", session.updatedAt)
            put("mode", session.mode.name)
        }
        writableDatabase.insertWithOnConflict(
            "sessions",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteSession(sessionId: String) {
        writableDatabase.delete("sessions", "id = ?", arrayOf(sessionId))
    }

    // --- Messages ---

    fun listMessages(sessionId: String): List<UiMessage> {
        val result = mutableListOf<UiMessage>()
        readableDatabase.rawQuery(
            """
            SELECT id, session_id, role, content, reasoning, tool_traces_json, model_used, created_at
            FROM messages WHERE session_id = ? ORDER BY created_at ASC
            """.trimIndent(),
            arrayOf(sessionId)
        ).use { c ->
            while (c.moveToNext()) {
                val traces = runCatching {
                    json.decodeFromString<List<ToolTrace>>(c.getString(5))
                }.getOrDefault(emptyList())
                result += UiMessage(
                    id = c.getString(0),
                    sessionId = c.getString(1),
                    role = runCatching { MessageRole.valueOf(c.getString(2)) }
                        .getOrDefault(MessageRole.ASSISTANT),
                    content = c.getString(3),
                    reasoning = c.getString(4),
                    toolTraces = traces,
                    modelUsed = c.getString(6),
                    createdAt = c.getLong(7),
                    isStreaming = false
                )
            }
        }
        return result
    }

    fun listAllMessages(limit: Int = 350): List<UiMessage> {
        val result = mutableListOf<UiMessage>()
        readableDatabase.rawQuery(
            """
            SELECT id, session_id, role, content, reasoning, tool_traces_json, model_used, created_at
            FROM messages ORDER BY created_at DESC LIMIT ?
            """.trimIndent(),
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val traces = runCatching {
                    json.decodeFromString<List<ToolTrace>>(c.getString(5))
                }.getOrDefault(emptyList())
                result += UiMessage(
                    id = c.getString(0),
                    sessionId = c.getString(1),
                    role = runCatching { MessageRole.valueOf(c.getString(2)) }
                        .getOrDefault(MessageRole.ASSISTANT),
                    content = c.getString(3),
                    reasoning = c.getString(4),
                    toolTraces = traces,
                    modelUsed = c.getString(6),
                    createdAt = c.getLong(7),
                    isStreaming = false
                )
            }
        }
        return result
    }

    fun upsertMessage(msg: UiMessage) {
        val cv = ContentValues().apply {
            put("id", msg.id)
            put("session_id", msg.sessionId)
            put("role", msg.role.name)
            put("content", msg.content)
            put("reasoning", msg.reasoning)
            put("tool_traces_json", json.encodeToString(msg.toolTraces))
            put("model_used", msg.modelUsed)
            put("created_at", msg.createdAt)
        }
        writableDatabase.insertWithOnConflict(
            "messages",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun clearSessionMessages(sessionId: String) {
        writableDatabase.delete("messages", "session_id = ?", arrayOf(sessionId))
    }

    fun deleteMessage(messageId: String) {
        writableDatabase.delete("messages", "id = ?", arrayOf(messageId))
    }

    fun renameSession(sessionId: String, newTitle: String) {
        val cv = ContentValues().apply {
            put("title", newTitle.trim().take(80))
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("sessions", cv, "id = ?", arrayOf(sessionId))
    }

    fun forkSession(sourceSessionId: String, newSessionId: String, newTitle: String): ChatSession? {
        val source = listSessions().firstOrNull { it.id == sourceSessionId } ?: return null
        val now = System.currentTimeMillis()
        val forked = ChatSession(
            id = newSessionId,
            title = newTitle.ifBlank { "${source.title} (fork)" }.take(80),
            createdAt = now,
            updatedAt = now,
            mode = source.mode
        )
        upsertSession(forked)
        listMessages(sourceSessionId).forEach { msg ->
            upsertMessage(
                msg.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    sessionId = newSessionId,
                    isStreaming = false
                )
            )
        }
        return forked
    }

    fun searchMessages(query: String, limit: Int = 12): List<Pair<String, UiMessage>> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val sessionTitles = listSessions().associate { it.id to it.title }
        val result = mutableListOf<Pair<String, UiMessage>>()
        readableDatabase.rawQuery(
            """
            SELECT id, session_id, role, content, reasoning, tool_traces_json, model_used, created_at
            FROM messages WHERE content LIKE ? ORDER BY created_at DESC LIMIT ?
            """.trimIndent(),
            arrayOf("%$q%", limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val sid = c.getString(1)
                val title = sessionTitles[sid] ?: sid.take(8)
                val msg = UiMessage(
                    id = c.getString(0),
                    sessionId = sid,
                    role = runCatching { MessageRole.valueOf(c.getString(2)) }
                        .getOrDefault(MessageRole.ASSISTANT),
                    content = c.getString(3),
                    reasoning = c.getString(4),
                    toolTraces = emptyList(),
                    modelUsed = c.getString(6),
                    createdAt = c.getLong(7),
                    isStreaming = false
                )
                result += title to msg
            }
        }
        return result
    }

    // --- Providers ---

    fun listProviders(): List<ProviderConfig> {
        val result = mutableListOf<ProviderConfig>()
        readableDatabase.rawQuery(
            "SELECT payload_json FROM providers ORDER BY priority ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                runCatching { json.decodeFromString<ProviderConfig>(c.getString(0)) }
                    .getOrNull()?.let { result += it }
            }
        }
        return result
    }

    fun upsertProvider(provider: ProviderConfig) {
        val cv = ContentValues().apply {
            put("id", provider.id)
            put("payload_json", json.encodeToString(provider))
            put("priority", provider.priority)
        }
        writableDatabase.insertWithOnConflict(
            "providers",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteProvider(id: String) {
        writableDatabase.delete("providers", "id = ?", arrayOf(id))
    }

    // --- MCP Servers ---

    fun listMcpServers(): List<McpServerConfig> {
        val result = mutableListOf<McpServerConfig>()
        readableDatabase.rawQuery("SELECT payload_json FROM mcp_servers", null).use { c ->
            while (c.moveToNext()) {
                runCatching { json.decodeFromString<McpServerConfig>(c.getString(0)) }
                    .getOrNull()?.let { result += it }
            }
        }
        return result
    }

    fun upsertMcpServer(server: McpServerConfig) {
        val cv = ContentValues().apply {
            put("id", server.id)
            put("payload_json", json.encodeToString(server))
        }
        writableDatabase.insertWithOnConflict(
            "mcp_servers",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteMcpServer(id: String) {
        writableDatabase.delete("mcp_servers", "id = ?", arrayOf(id))
    }

    // --- Cron Jobs ---

    fun listCronJobs(): List<CronJob> {
        val result = mutableListOf<CronJob>()
        readableDatabase.rawQuery("SELECT payload_json FROM cron_jobs", null).use { c ->
            while (c.moveToNext()) {
                runCatching { json.decodeFromString<CronJob>(c.getString(0)) }
                    .getOrNull()?.let { result += it }
            }
        }
        return result.sortedBy { it.title.lowercase() }
    }

    fun upsertCronJob(job: CronJob) {
        val cv = ContentValues().apply {
            put("id", job.id)
            put("payload_json", json.encodeToString(job))
        }
        writableDatabase.insertWithOnConflict(
            "cron_jobs",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteCronJob(id: String) {
        writableDatabase.delete("cron_jobs", "id = ?", arrayOf(id))
    }

    // --- Key-Value ---

    fun getKv(key: String): String? =
        readableDatabase.rawQuery(
            "SELECT v FROM kv_store WHERE k = ?",
            arrayOf(key)
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    fun setKv(key: String, value: String) {
        val cv = ContentValues().apply {
            put("k", key)
            put("v", value)
        }
        writableDatabase.insertWithOnConflict(
            "kv_store",
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    companion object {
        private const val DB_NAME = "hermes_native.db"
        private const val DB_VERSION = 1
    }
}
