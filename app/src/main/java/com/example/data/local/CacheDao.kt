package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CacheDao {
  @Query("SELECT * FROM cached_rows ORDER BY pos ASC")
  suspend fun getAllCachedRows(): List<CachedRowEntity>

  @Query("SELECT * FROM cached_rows ORDER BY pos ASC")
  fun observeCachedRows(): Flow<List<CachedRowEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCachedRows(rows: List<CachedRowEntity>)

  @Query("DELETE FROM cached_rows")
  suspend fun clearCachedRows()

  @Query("DELETE FROM cached_rows WHERE rowKey IN (:keys)")
  suspend fun deleteCachedRowsByKeys(keys: List<String>)

  @Transaction
  suspend fun syncCachedRowsIncremental(upserts: List<CachedRowEntity>, deleteKeys: List<String>) {
    deleteKeys.chunked(500).forEach { chunk ->
      deleteCachedRowsByKeys(chunk)
    }
    if (upserts.isNotEmpty()) {
      insertCachedRows(upserts)
    }
  }

  @Transaction
  suspend fun replaceCachedRows(rows: List<CachedRowEntity>) {
    clearCachedRows()
    if (rows.isNotEmpty()) insertCachedRows(rows)
  }

  @Query("SELECT * FROM synced_snapshot ORDER BY pos ASC")
  suspend fun getSyncedSnapshot(): List<SyncedSnapshotEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSyncedSnapshot(rows: List<SyncedSnapshotEntity>)

  @Query("DELETE FROM synced_snapshot")
  suspend fun clearSyncedSnapshot()

  @Query("DELETE FROM synced_snapshot WHERE rowKey IN (:keys)")
  suspend fun deleteSyncedSnapshotByKeys(keys: List<String>)

  @Transaction
  suspend fun syncSyncedSnapshotIncremental(upserts: List<SyncedSnapshotEntity>, deleteKeys: List<String>) {
    deleteKeys.chunked(500).forEach { chunk ->
      deleteSyncedSnapshotByKeys(chunk)
    }
    if (upserts.isNotEmpty()) {
      insertSyncedSnapshot(upserts)
    }
  }

  @Transaction
  suspend fun replaceSyncedSnapshot(rows: List<SyncedSnapshotEntity>) {
    clearSyncedSnapshot()
    if (rows.isNotEmpty()) insertSyncedSnapshot(rows)
  }

  @Query("SELECT * FROM pending_student_actions ORDER BY id ASC")
  suspend fun getPendingStudentActions(): List<PendingStudentActionEntity>

  @Query("SELECT COUNT(*) FROM pending_student_actions")
  fun observePendingStudentActionCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun enqueueStudentAction(action: PendingStudentActionEntity)

  @Query("DELETE FROM pending_student_actions WHERE id = :id")
  suspend fun deleteStudentAction(id: Long)

  @Query("DELETE FROM pending_student_actions")
  suspend fun clearPendingStudentActions()

  @Query("SELECT * FROM wa_cache WHERE id = 1")
  suspend fun getWaCache(): WaCacheEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveWaCache(cache: WaCacheEntity)

  @Query("DELETE FROM wa_cache")
  suspend fun clearWaCache()

  @Transaction
  suspend fun clearAll() {
    clearCachedRows()
    clearSyncedSnapshot()
    clearPendingStudentActions()
    clearWaCache()
  }
}
