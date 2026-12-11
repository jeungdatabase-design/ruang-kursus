package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_rows")
data class CachedRowEntity(
  @PrimaryKey val rowKey: String,
  val kind: String,
  val rowId: String,
  val pos: Int,
  val dataJson: String,
)

@Entity(tableName = "synced_snapshot")
data class SyncedSnapshotEntity(
  @PrimaryKey val rowKey: String,
  val kind: String,
  val rowId: String,
  val pos: Int,
  val dataJson: String,
)

@Entity(tableName = "pending_student_actions")
data class PendingStudentActionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val actionType: String, // "selesai" or "konfirmasi"
  val payloadJson: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "wa_cache")
data class WaCacheEntity(
  @PrimaryKey val id: Int = 1,
  val cfgJson: String,
  val logJson: String,
  val updatedAt: Long = System.currentTimeMillis(),
)

