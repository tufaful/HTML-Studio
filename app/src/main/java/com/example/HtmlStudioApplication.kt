package com.example

import android.app.Application
import com.example.data.db.HtmlStudioDatabase
import com.example.data.prefs.StudioPreferences
import com.example.data.repo.ProjectRepository

class AppContainer(application: Application) {
    val database: HtmlStudioDatabase = HtmlStudioDatabase.getInstance(application)
    val preferences: StudioPreferences = StudioPreferences(application)
    val repository: ProjectRepository = ProjectRepository(application, database.projectDao())
}

class HtmlStudioApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
