package com.awbp.bookwave.core.tts

import com.awbp.bookwave.core.database.BookWaveDatabase
import com.awbp.bookwave.core.database.ListeningEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import org.readium.r2.shared.publication.Locator

internal data class ListeningPosition(
    val page: Int? = null,
    val locator: Locator? = null,
    val chunk: Int = 0,
)

internal class ListeningRepository @Inject constructor(database: BookWaveDatabase) {
    private val dao = database.listeningDao()

    fun observe(id: String) = dao.observe(id).map { row ->
        if (row == null || row.chunk < 0) return@map null
        val locator = row.locator?.let {
            runCatching { Locator.fromJSON(JSONObject(it)) }.getOrNull() ?: return@map null
        }
        ListeningPosition(row.page, locator, row.chunk)
    }

    suspend fun save(id: String, position: ListeningPosition) {
        dao.save(ListeningEntity(id, position.page, position.locator?.toJSON()?.toString(), position.chunk))
    }

    suspend fun clear(id: String) = dao.clear(id)
}
