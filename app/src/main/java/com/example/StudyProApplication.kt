package com.example

import android.app.Application
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.SessionManager
import com.example.data.local.StudyProDatabase
import com.example.data.repository.StudyProRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val database: StudyProDatabase by lazy { StudyProDatabase.getInstance(application) }
    val sessionManager: SessionManager by lazy { SessionManager(application) }
    val aiRepository: AiRepository by lazy { PlaceholderAiRepository() }
    val repository: StudyProRepository by lazy {
        StudyProRepository(
            context = application,
            dao = database.dao(),
            aiRepository = aiRepository,
            sessionManager = sessionManager
        )
    }
}

class StudyProApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.seedIfNeeded()
        }
    }
}
