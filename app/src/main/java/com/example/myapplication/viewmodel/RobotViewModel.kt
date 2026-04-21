package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.ChatMessage
import com.example.myapplication.data.QrCodeData
import com.example.myapplication.data.RetrofitClient
import com.example.myapplication.data.TaskStatus
import com.google.gson.Gson
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RobotViewModel : ViewModel() {

    private val gson = Gson()
    private val api get() = RetrofitClient.apiService

    private val _qrData = MutableStateFlow<QrCodeData?>(null)
    val qrData: StateFlow<QrCodeData?> = _qrData.asStateFlow()

    private val _isApplying = MutableStateFlow(false)
    val isApplying: StateFlow<Boolean> = _isApplying.asStateFlow()

    private val _applyError = MutableStateFlow<String?>(null)
    val applyError: StateFlow<String?> = _applyError.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _taskStatus = MutableStateFlow<TaskStatus?>(null)
    val taskStatus: StateFlow<TaskStatus?> = _taskStatus.asStateFlow()

    private val _isSendingTask = MutableStateFlow(false)
    val isSendingTask: StateFlow<Boolean> = _isSendingTask.asStateFlow()

    private val _isTaskRunning = MutableStateFlow(false)
    val isTaskRunning: StateFlow<Boolean> = _isTaskRunning.asStateFlow()

    var isDemoMode = false
        private set

    private var pollingJob: Job? = null

    private val demoTasks = listOf(
        "order the food",
        "restaurant serving the food",
        "Delivery robot picking the food",
        "Delivery robot sending the food",
        "Assign RobotDog to pick up the meal",
        "order finish"
    )

    fun enableDemoMode() {
        isDemoMode = true
    }

    fun disableDemoMode() {
        isDemoMode = false
    }

    fun parseQrCode(json: String): Boolean {
        return try {
            val data = gson.fromJson(json, QrCodeData::class.java)
            _qrData.value = data
            true
        } catch (e: Exception) {
            false
        }
    }

    fun applyId(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isApplying.value = true
            _applyError.value = null
            if (isDemoMode) {
                delay(800)
                _isApplying.value = false
                onSuccess()
                return@launch
            }
            try {
                val response = api.applyId()
                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    _applyError.value = "Registration failed: ${response.code()}"
                }
            } catch (e: Exception) {
                _applyError.value = "Network error: ${e.localizedMessage}"
            } finally {
                _isApplying.value = false
            }
        }
    }

    fun sendTask(text: String) {
        if (text.isBlank()) return

        // Reset task status for the new task
        pollingJob?.cancel()
        _isTaskRunning.value = false
        _taskStatus.value = null

        _chatMessages.value = _chatMessages.value + ChatMessage(
            content = text,
            isUser = true
        )

        viewModelScope.launch {
            _isSendingTask.value = true
            android.util.Log.d("RobotViewModel", "sendTask: isDemoMode=$isDemoMode")
            if (isDemoMode) {
                delay(600)
                _isSendingTask.value = false
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    content = "Task received! I'm now coordinating the task execution. You can track the progress below.",
                    isUser = false
                )
                startDemoPolling()
                return@launch
            }
            try {
                android.util.Log.d("RobotViewModel", "Calling startTask...")
                val response = api.startTask()
                android.util.Log.d("RobotViewModel", "startTask response: ${response.isSuccessful}, code=${response.code()}")
                if (response.isSuccessful) {
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        content = "Task received! I'm now coordinating the task execution. You can track the progress below.",
                        isUser = false
                    )
                    startPollingTaskStatus()
                } else {
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        content = "Failed to start task. Please try again.",
                        isUser = false
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("RobotViewModel", "startTask error: ${e.message}", e)
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    content = "Network error: ${e.localizedMessage}",
                    isUser = false
                )
            } finally {
                _isSendingTask.value = false
            }
        }
    }

    private fun startDemoPolling() {
        pollingJob?.cancel()
        _isTaskRunning.value = true
        pollingJob = viewModelScope.launch {
            for (i in demoTasks.indices) {
                _taskStatus.value = TaskStatus(
                    tasks = demoTasks,
                    currentTask = demoTasks[i]
                )
                delay(3000)
            }
            _isTaskRunning.value = false
        }
    }

    private fun startPollingTaskStatus() {
        pollingJob?.cancel()
        _isTaskRunning.value = true
        android.util.Log.d("RobotViewModel", "startPollingTaskStatus: started")
        pollingJob = viewModelScope.launch {
            while (true) {
                try {
                    android.util.Log.d("RobotViewModel", "Polling phone-status...")
                    val response = api.getPhoneStatus()
                    android.util.Log.d("RobotViewModel", "phone-status response: ${response.isSuccessful}")
                    if (response.isSuccessful) {
                        response.body()?.let { status ->
                            android.util.Log.d("RobotViewModel", "phone-status: tasks=${status.tasks}, current=${status.currentTask}")
                            _taskStatus.value = status
                            val lastTask = status.tasks.lastOrNull()
                            if (status.currentTask == lastTask) {
                                android.util.Log.d("RobotViewModel", "Last task reached, stopping poll")
                                _isTaskRunning.value = false
                                pollingJob?.cancel()
                                return@launch
                            }
                        } ?: android.util.Log.w("RobotViewModel", "phone-status body is null")
                    } else {
                        android.util.Log.w("RobotViewModel", "phone-status failed: ${response.code()}")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("RobotViewModel", "phone-status error: ${e.message}")
                }
                delay(3000)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
}
