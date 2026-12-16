package com.example.dbmeter.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class AndroidReferenceHeadphoneDatabase(context: Context) : ReferenceHeadphoneDatabase {
    private val json = Json { ignoreUnknownKeys = true }
    private val remoteFile = File(context.filesDir, REMOTE_FILE_NAME)

    private val bundled: List<ReferenceHeadphoneSpec> by lazy {
        try {
            parse(
                context.assets.open("reference_headphones.json").bufferedReader().use { it.readText() },
                validate = false
            )
        } catch (e: Exception) {
            emptyList()
        }
    }

    private val initialMerged: List<ReferenceHeadphoneSpec> by lazy {
        ReferenceMerge.merge(bundled, loadRemote())
    }

    @Volatile
    private var updatedMerged: List<ReferenceHeadphoneSpec>? = null

    private val merged: List<ReferenceHeadphoneSpec>
        get() = updatedMerged ?: initialMerged


    private fun parse(text: String, validate: Boolean): List<ReferenceHeadphoneSpec> =
        json.parseToJsonElement(text).jsonArray.mapNotNull { element ->
            try {
                val spec = json.decodeFromJsonElement<ReferenceHeadphoneSpec>(element)
                if (!validate || ReferenceMerge.isValid(spec)) spec else null
            } catch (e: Exception) {
                null // одна погана позначка не ламає весь список
            }
        }

    private fun loadRemote(): List<ReferenceHeadphoneSpec> = try {
        if (remoteFile.exists()) parse(remoteFile.readText(), validate = true) else emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    override fun search(query: String): List<ReferenceHeadphoneSpec> =
        ReferenceSearch.search(merged, query)

    override fun entryCount(): Int = merged.size

    override fun supportsUpdate(): Boolean = true

    override suspend fun updateFromServer(): ReferenceUpdateResult = withContext(Dispatchers.IO) {
        val failed = ReferenceUpdateResult(ReferenceUpdateStatus.FAILED, total = merged.size)
        try {
            val text = download(SOURCE_URL) ?: return@withContext failed
            val parsed = parse(text, validate = true).take(MAX_ENTRIES)
            if (parsed.isEmpty()) return@withContext failed

            val before = merged
            val after = ReferenceMerge.merge(bundled, parsed)

            // Атомарний запис: спершу тимчасовий файл, потім перейменування
            val temp = File(remoteFile.parentFile, "$REMOTE_FILE_NAME.tmp")
            temp.writeText(text)
            if (!temp.renameTo(remoteFile)) {
                remoteFile.delete()
                if (!temp.renameTo(remoteFile)) return@withContext failed
            }

            updatedMerged = after
            ReferenceUpdateResult(
                status = if (after != before) ReferenceUpdateStatus.UPDATED else ReferenceUpdateStatus.NO_CHANGES,
                added = ReferenceMerge.countNew(before, after),
                total = after.size
            )
        } catch (e: Exception) {
            failed
        }
    }

    private fun download(urlText: String): String? {
        if (!urlText.startsWith("https://")) return null
        val connection = URL(urlText).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = true
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            if (connection.contentLengthLong > MAX_BYTES) return null

            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BYTES) return null
                    out.write(buffer, 0, read)
                }
            }
            return String(out.toByteArray(), Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val REMOTE_FILE_NAME = "remote_reference_headphones.json"
        private const val SOURCE_URL =
            "https://raw.githubusercontent.com/rarmax00/dbmeter/main/androidApp/src/main/assets/reference_headphones.json"
        private const val MAX_BYTES = 2_000_000
        private const val MAX_ENTRIES = 5_000
    }
}