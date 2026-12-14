package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules ORDER BY appName ASC")
    fun observeAllRules(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules")
    suspend fun getAllRulesOnce(): List<AppRuleEntity>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getRule(packageName: String): AppRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AppRuleEntity)

    @Query("DELETE FROM app_rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)
}

@Dao
interface ActivityEventDao {
    @Query("SELECT * FROM activity_events ORDER BY timestamp DESC LIMIT 100")
    fun observeRecentEvents(): Flow<List<ActivityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: ActivityEventEntity)

    @Query("DELETE FROM activity_events")
    suspend fun clearAllEvents()
}

@Dao
interface AuthorizedLinkDao {
    @Query("SELECT * FROM authorized_links ORDER BY createdAt DESC")
    fun observeAllLinks(): Flow<List<AuthorizedLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: AuthorizedLinkEntity)

    @Query("DELETE FROM authorized_links WHERE id = :id")
    suspend fun deleteLinkById(id: Long)
}

@Dao
interface AuthorizedConsoleDao {
    @Query("SELECT * FROM authorized_consoles ORDER BY lastSyncedAt DESC")
    fun observeAllConsoles(): Flow<List<AuthorizedConsoleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsole(console: AuthorizedConsoleEntity)

    @Query("DELETE FROM authorized_consoles WHERE id = :id")
    suspend fun deleteConsoleById(id: Long)
}

@Dao
interface SpotifyTrackDao {
    @Query("SELECT * FROM spotify_tracks ORDER BY addedAt DESC")
    fun observeAllTracks(): Flow<List<SpotifyTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: SpotifyTrackEntity)

    @Query("DELETE FROM spotify_tracks WHERE id = :id")
    suspend fun deleteTrackById(id: Long)
}
