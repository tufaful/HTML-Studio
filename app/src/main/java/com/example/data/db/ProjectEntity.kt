package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val mode: String, // SINGLE_FILE or MULTI_FILE
    val entryFile: String = "index.html",
    val templateId: String = "blank",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey val compositeKey: String, // "$projectId::$relativePath"
    val projectId: String,
    val projectName: String,
    val relativePath: String,
    val fileName: String,
    val openedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recovery_drafts")
data class RecoveryDraftEntity(
    @PrimaryKey val compositeKey: String, // "$projectId::$relativePath"
    val projectId: String,
    val relativePath: String,
    val content: String,
    val savedAt: Long = System.currentTimeMillis()
)
