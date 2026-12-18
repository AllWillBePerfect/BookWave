package com.awbp.bookwave.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "listening_positions",
    foreignKeys = [ForeignKey(
        entity = BookEntity::class,
        parentColumns = ["id"],
        childColumns = ["bookId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class ListeningEntity(
    @PrimaryKey val bookId: String,
    val page: Int?,
    val locator: String?,
    val chunk: Int,
)

@Dao
interface ListeningDao {
    @Query("SELECT * FROM listening_positions WHERE bookId = :id")
    fun observe(id: String): Flow<ListeningEntity?>

    @Upsert
    suspend fun save(position: ListeningEntity)

    @Query("DELETE FROM listening_positions WHERE bookId = :id")
    suspend fun clear(id: String)
}
