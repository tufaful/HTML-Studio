package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("UPDATE projects SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touchProject(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE projects SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameProject(id: String, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE projects SET entryFile = :entryFile, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateProjectEntryFile(id: String, entryFile: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Query("SELECT * FROM recent_files ORDER BY openedAt DESC LIMIT 12")
    fun observeRecentFiles(): Flow<List<RecentFileEntity>>

    @Query("SELECT * FROM recent_files WHERE projectId = :projectId")
    suspend fun getRecentFilesForProject(projectId: String): List<RecentFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentFile(entry: RecentFileEntity)

    @Query("UPDATE recent_files SET projectName = :projectName WHERE projectId = :projectId")
    suspend fun updateRecentFilesProjectName(projectId: String, projectName: String)

    @Query("DELETE FROM recent_files WHERE compositeKey = :compositeKey")
    suspend fun deleteRecentFile(compositeKey: String)

    @Query("DELETE FROM recent_files WHERE projectId = :projectId AND (relativePath = :exactPath OR relativePath LIKE :folderPrefix)")
    suspend fun deleteRecentFilesByPrefix(projectId: String, exactPath: String, folderPrefix: String)

    @Query("DELETE FROM recent_files WHERE projectId = :projectId")
    suspend fun deleteRecentFilesForProject(projectId: String)

    @Query("SELECT * FROM recovery_drafts WHERE projectId = :projectId")
    suspend fun getDraftsForProject(projectId: String): List<RecoveryDraftEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: RecoveryDraftEntity)

    @Query("DELETE FROM recovery_drafts WHERE compositeKey = :compositeKey")
    suspend fun deleteDraft(compositeKey: String)

    @Query("DELETE FROM recovery_drafts WHERE projectId = :projectId AND (relativePath = :exactPath OR relativePath LIKE :folderPrefix)")
    suspend fun deleteDraftsByPrefix(projectId: String, exactPath: String, folderPrefix: String)

    @Query("DELETE FROM recovery_drafts WHERE projectId = :projectId")
    suspend fun deleteDraftsForProject(projectId: String)

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun countProjects(): Int
}
