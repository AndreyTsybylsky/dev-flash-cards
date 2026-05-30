package com.example.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class DeckProgress(
    val deckName: String,
    val totalCount: Int,
    val learnedCount: Int,
    val masteredCount: Int,
    val toReviewCount: Int
)

data class LibraryStats(
    val totalCount: Int,
    val learnedCount: Int,
    val masteredCount: Int,
    val toReviewCount: Int
)

@Dao
interface CardDao {
    @Query("SELECT * FROM cards ORDER BY createdAt DESC")
    fun getAllCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckName = :deckName ORDER BY createdAt DESC")
    fun getCardsForDeck(deckName: String): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE deckName = :deckName AND nextReviewDate <= :now ORDER BY createdAt DESC")
    fun getDueCardsForDeck(deckName: String, now: Long): Flow<List<CardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: CardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<CardEntity>)

    @Update
    suspend fun updateCard(card: CardEntity)

    @Query("DELETE FROM cards WHERE id = :id")
    suspend fun deleteCardById(id: Long)

    @Query("DELETE FROM cards WHERE deckName = :deckName")
    suspend fun deleteDeck(deckName: String)

    @Query("""
        SELECT 
            deckName,
            COUNT(*) as totalCount,
            SUM(CASE WHEN repetitions > 0 THEN 1 ELSE 0 END) as learnedCount,
            SUM(CASE WHEN repetitions >= 3 THEN 1 ELSE 0 END) as masteredCount,
            SUM(value) as toReviewCount
        FROM (
            SELECT *, CASE WHEN nextReviewDate <= :now THEN 1 ELSE 0 END as value FROM cards
        )
        GROUP BY deckName
    """)
    fun getDeckProgressList(now: Long): Flow<List<DeckProgress>>

    @Query("""
        SELECT 
            COUNT(*) as totalCount,
            SUM(CASE WHEN repetitions > 0 THEN 1 ELSE 0 END) as learnedCount,
            SUM(CASE WHEN repetitions >= 3 THEN 1 ELSE 0 END) as masteredCount,
            SUM(CASE WHEN nextReviewDate <= :now THEN 1 ELSE 0 END) as toReviewCount
        FROM cards
    """)
    fun getLibraryStatsDirect(now: Long): Flow<LibraryStats?>
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY createdAt DESC")
    fun getAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    suspend fun getCourseById(id: String): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourseById(id: String)
}
