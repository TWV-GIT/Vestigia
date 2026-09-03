package be.wolf.metalfinds.data.export

import be.wolf.metalfinds.data.FindDao

object ExportStatusService {
    suspend fun markExported(findDao: FindDao, ids: List<String>, now: Long = System.currentTimeMillis()) {
        if (ids.isEmpty()) return
        ids.distinct().chunked(150).forEach { chunk ->
            findDao.updateStatusBatchWithExportedAt(chunk, status = "exported", exportedAt = now, updatedAt = now)
        }
    }
}
