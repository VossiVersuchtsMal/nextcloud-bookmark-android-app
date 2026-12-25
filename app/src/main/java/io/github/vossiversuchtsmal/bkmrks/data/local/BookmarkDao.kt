package io.github.vossiversuchtsmal.bkmrks.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks WHERE isPendingDelete = 0 ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getById(id: Long): BookmarkEntity?

    @Query("SELECT * FROM bookmarks WHERE isDirty = 1 AND isPendingDelete = 0")
    suspend fun getDirty(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE isPendingDelete = 1")
    suspend fun getPendingDelete(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks")
    suspend fun deleteAll()

    @Query("SELECT tags FROM bookmarks WHERE isPendingDelete = 0 AND tags != ''")
    suspend fun getAllTagStrings(): List<String>

    // Records that came from the server and have no local changes
    @Query("SELECT id FROM bookmarks WHERE id > 0 AND isDirty = 0 AND isPendingDelete = 0")
    suspend fun getCleanIds(): List<Long>

    // Older SQLite versions allow 999 variables per statement: pass ids in chunks
    @Query("DELETE FROM bookmarks WHERE id IN (:ids) AND isDirty = 0 AND isPendingDelete = 0")
    suspend fun deleteClean(ids: List<Long>)

    @Query("SELECT id FROM bookmarks WHERE isDirty = 1 OR isPendingDelete = 1")
    suspend fun getLocallyChangedIds(): List<Long>
}
