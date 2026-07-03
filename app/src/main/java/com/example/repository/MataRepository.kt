package com.example.repository

import com.example.db.CycleLog
import com.example.db.CycleLogDao
import com.example.db.UserMeta
import com.example.db.UserMetaDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import android.util.Log

class MataRepository(
    private val cycleLogDao: CycleLogDao,
    private val userMetaDao: UserMetaDao
) {
    companion object {
        private const val TAG = "MataRepository"
    }

    // Expose all cycle logs reactively with error boundaries
    val allCycleLogs: Flow<List<CycleLog>> = cycleLogDao.getAllCycleLogs()
        .catch { e ->
            Log.e(TAG, "Error flowing cycle logs from SQLite", e)
            emit(emptyList()) // robust fallback: emit empty list on database read crash
        }

    suspend fun saveCycleLog(log: CycleLog): Result<Unit> {
        return try {
            cycleLogDao.insertOrReplace(log)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving cycle log: ${log.id}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteCycleLog(id: String): Result<Unit> {
        return try {
            cycleLogDao.deleteById(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting cycle log: $id", e)
            Result.failure(e)
        }
    }

    suspend fun getUserMeta(key: String): Result<String?> {
        return try {
            val meta = userMetaDao.getValueByKey(key)
            Result.success(meta?.value)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting user meta for key: $key", e)
            Result.failure(e)
        }
    }

    suspend fun saveUserMeta(key: String, value: String): Result<Unit> {
        return try {
            userMetaDao.insertOrReplace(UserMeta(key, value))
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving user meta: $key -> $value", e)
            Result.failure(e)
        }
    }
}
