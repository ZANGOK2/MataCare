package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserMetaDao {
    @Query("SELECT * FROM user_meta WHERE `key` = :key LIMIT 1")
    suspend fun getValueByKey(key: String): UserMeta?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(userMeta: UserMeta)
}
