package com.gitdrop.app.ui.screen.tasks

import androidx.lifecycle.ViewModel
import com.gitdrop.app.domain.model.PushTaskState
import com.gitdrop.app.service.PushTaskManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskManager: PushTaskManager
) : ViewModel() {

    val tasks: StateFlow<List<PushTaskState>> = taskManager.tasks

    fun cancelTask(taskId: String) {
        taskManager.cancelTask(taskId)
    }

    fun retryTask(taskId: String) {
        taskManager.retryTask(taskId)
    }

    fun clearHistory() {
        taskManager.clearHistory()
    }
}
