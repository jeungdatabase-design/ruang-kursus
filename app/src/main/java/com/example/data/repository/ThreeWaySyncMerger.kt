package com.example.data.repository

import com.example.data.model.RowPayload
import com.example.data.remote.PendingChange
import com.example.data.remote.PendingDelete
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

data class ThreeWayMergeResult(
  val mergedRows: Map<String, RowPayload>,
  val changesToPush: List<PendingChange>,
  val deletesToPush: List<PendingDelete>,
  val remoteMergedCount: Int,
  val conflictCount: Int,
)

/**
 * Performs a row-level 3-way merge between:
 * - [baseRows]: last known server snapshot (`SyncedSnapshotEntity`)
 * - [localRows]: current local cached state (`CachedRowEntity`)
 * - [serverRows]: latest state fetched from Supabase (`rk_muat`)
 *
 * Designed so multi-device edits on different rows never clobber one another,
 * and concurrent updates to attendance (`a`) or student completion (`done`)
 * union both sets instead of losing records.
 */
object ThreeWaySyncMerger {
  private val moshi: Moshi = Moshi.Builder().build()
  private val mapAdapter: JsonAdapter<Map<String, Any?>> =
    moshi.adapter(
      Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )
  private val strListAdapter: JsonAdapter<List<String>> =
    moshi.adapter(Types.newParameterizedType(List::class.java, String::class.java))

  fun merge(
    baseRows: Map<String, RowPayload>,
    localRows: Map<String, RowPayload>,
    serverRows: Map<String, RowPayload>,
  ): ThreeWayMergeResult {
    val allKeys = LinkedHashSet<String>(baseRows.size + localRows.size + serverRows.size)
    allKeys.addAll(serverRows.keys)
    allKeys.addAll(localRows.keys)
    allKeys.addAll(baseRows.keys)

    val merged = LinkedHashMap<String, RowPayload>()
    val changes = mutableListOf<PendingChange>()
    val deletes = mutableListOf<PendingDelete>()
    var remoteMergedCount = 0
    var conflictCount = 0

    for (key in allKeys) {
      val base = baseRows[key]
      val local = localRows[key]
      val server = serverRows[key]

      val localChanged = !rowsEqual(base, local)
      val serverChanged = !rowsEqual(base, server)

      when {
        // Only server changed (or neither changed): adopt server state cleanly
        !localChanged -> {
          if (server != null) {
            merged[key] = server
          }
          if (serverChanged) {
            remoteMergedCount++
          }
        }

        // Only local changed while server stayed at base: push local change/delete
        !serverChanged -> {
          if (local != null) {
            merged[key] = local
            val dataChanged = base == null || base.dataJson != local.dataJson
            changes.add(
              PendingChange(
                kind = local.kind,
                id = local.id,
                pos = local.pos,
                dataJson = if (dataChanged) local.dataJson else null,
              )
            )
          } else if (base != null) {
            deletes.add(PendingDelete(kind = base.kind, id = base.id))
          }
        }

        // Both sides match already
        rowsEqual(local, server) -> {
          if (server != null) {
            merged[key] = server
          }
        }

        // Concurrent edit/delete conflict on the exact same row key
        else -> {
          val resolved = resolveSameRowConflict(base, local, server)
          if (resolved != null) {
            merged[key] = resolved
            val dataChanged = server == null || server.dataJson != resolved.dataJson
            if (server == null || resolved.dataJson != server.dataJson || resolved.pos != server.pos) {
              changes.add(
                PendingChange(
                  kind = resolved.kind,
                  id = resolved.id,
                  pos = resolved.pos,
                  dataJson = if (dataChanged) resolved.dataJson else null,
                )
              )
            }
          } else if (server != null) {
            deletes.add(PendingDelete(kind = server.kind, id = server.id))
          }
          conflictCount++
        }
      }
    }

    return ThreeWayMergeResult(
      mergedRows = merged,
      changesToPush = changes,
      deletesToPush = deletes,
      remoteMergedCount = remoteMergedCount,
      conflictCount = conflictCount,
    )
  }

  private fun rowsEqual(a: RowPayload?, b: RowPayload?): Boolean {
    if (a === b) return true
    if (a == null || b == null) return false
    return a.kind == b.kind && a.id == b.id && a.pos == b.pos && a.dataJson == b.dataJson
  }

  private fun resolveSameRowConflict(
    base: RowPayload?,
    local: RowPayload?,
    server: RowPayload?,
  ): RowPayload? {
    if (local == null) return null // local deleted
    if (server == null) return local // server deleted, local edited -> keep local edit

    if (local.kind == "a") {
      val mergedAttendance = tryMergeAttendanceJson(base?.dataJson, local.dataJson, server.dataJson)
      if (mergedAttendance != null) {
        return local.copy(dataJson = mergedAttendance)
      }
    } else if (local.kind == "done") {
      val mergedDone = tryMergeStringArrayJson(base?.dataJson, local.dataJson, server.dataJson)
      if (mergedDone != null) {
        return local.copy(dataJson = mergedDone)
      }
    }
    return local
  }

  private fun threeWayMergeSets(
    baseItems: List<String>,
    localItems: List<String>,
    serverItems: List<String>,
  ): List<String> {
    val baseSet = baseItems.toSet()
    val localSet = localItems.toSet()
    val removedLocally = baseSet - localSet
    val addedLocally = localSet - baseSet
    val result = LinkedHashSet<String>()
    for (item in serverItems) {
      if (item !in removedLocally) result.add(item)
    }
    for (item in addedLocally) {
      result.add(item)
    }
    return result.toList()
  }

  private fun extractStringList(value: Any?): List<String> =
    (value as? List<*>)?.mapNotNull { it as? String }?.filter { it.isNotEmpty() }.orEmpty()

  private fun tryMergeAttendanceJson(
    baseJson: String?,
    localJson: String,
    serverJson: String,
  ): String? =
    runCatching {
      val bMap = baseJson?.let { runCatching { mapAdapter.fromJson(it) }.getOrNull() }
      val lMap = mapAdapter.fromJson(localJson) ?: return@runCatching null
      val sMap = mapAdapter.fromJson(serverJson)?.toMutableMap() ?: return@runCatching null
      val mergedList =
        threeWayMergeSets(
          baseItems = extractStringList(bMap?.get("p")),
          localItems = extractStringList(lMap["p"]),
          serverItems = extractStringList(sMap["p"]),
        )
      sMap["p"] = mergedList
      val localSem = (lMap["sem"] as? String).orEmpty()
      if (localSem.isNotBlank()) {
        sMap["sem"] = localSem
      }
      mapAdapter.toJson(sMap)
    }.getOrNull()

  private fun tryMergeStringArrayJson(
    baseJson: String?,
    localJson: String,
    serverJson: String,
  ): String? =
    runCatching {
      val baseList =
        baseJson?.let { runCatching { strListAdapter.fromJson(it) }.getOrNull() }.orEmpty()
      val localList = strListAdapter.fromJson(localJson) ?: return@runCatching null
      val serverList = strListAdapter.fromJson(serverJson) ?: return@runCatching null
      val mergedList = threeWayMergeSets(baseList, localList, serverList)
      strListAdapter.toJson(mergedList)
    }.getOrNull()
}
