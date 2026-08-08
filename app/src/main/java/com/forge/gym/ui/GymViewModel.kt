package com.forge.gym.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.forge.gym.data.AttendancePoint
import com.forge.gym.data.GymRepository
import com.forge.gym.data.GymSettings
import com.forge.gym.data.MonthlyRevenue
import com.forge.gym.data.SupabaseBackend
import com.forge.gym.data.CloudRole
import com.forge.gym.data.local.MemberEntity
import com.forge.gym.data.local.PaymentEntity
import com.forge.gym.data.local.AttendanceEntity
import com.forge.gym.domain.DashboardMath
import com.forge.gym.domain.DashboardMetrics
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

data class GymUiState(
    val members: List<MemberEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val settings: GymSettings = GymSettings(),
    val metrics: DashboardMetrics = DashboardMetrics(0, 0, 0, 0, 0),
    val attendance: List<AttendancePoint> = emptyList(),
    val monthlyRevenue: List<MonthlyRevenue> = emptyList(),
    val attendanceSessions: List<AttendanceEntity> = emptyList(),
)

enum class AppRole { Owner, Member }

data class AuthUiState(
    val configured: Boolean = false,
    val loading: Boolean = false,
    val role: AppRole? = null,
    val error: String? = null,
)

class GymViewModel(
    private val repository: GymRepository,
    private val supabase: SupabaseBackend,
) : ViewModel() {
    private var realtimeJob: Job? = null
    private val _authState = MutableStateFlow(AuthUiState(configured = supabase.isConfigured))
    val authState = _authState.asStateFlow()
    val uiState: StateFlow<GymUiState> = combine(
        repository.members,
        repository.payments,
        repository.settings,
        repository.attendance,
    ) { members, payments, settings, attendance ->
        GymUiState(
            members = members,
            payments = payments,
            settings = settings,
            metrics = DashboardMath.calculate(members, payments),
            attendance = repository.attendanceToday(attendance),
            monthlyRevenue = repository.monthlyRevenue(payments),
            attendanceSessions = attendance,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GymUiState())

    init {
        viewModelScope.launch { repository.seedDemoDataIfEmpty() }
        viewModelScope.launch {
            supabase.authenticated.collect { authenticated ->
                if (authenticated && _authState.value.role == null) refreshCloudRole()
            }
        }
    }

    fun addMember(name: String, age: Int, phone: String, plan: String) {
        viewModelScope.launch { repository.addMember(name, age, phone, plan) }
    }

    fun addPayment(memberName: String, amount: Long, medium: String) {
        viewModelScope.launch { repository.addPayment(memberName, amount, medium) }
    }

    fun saveReminder(value: String) {
        viewModelScope.launch { repository.saveReminder(value) }
    }

    fun savePlans(monthly: String, quarterly: String) {
        viewModelScope.launch { repository.savePlans(monthly, quarterly) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun checkIn(member: MemberEntity) {
        viewModelScope.launch { repository.checkIn(member) }
    }

    fun checkOut(attendanceId: Long) {
        viewModelScope.launch { repository.checkOut(attendanceId) }
    }

    fun ownerUpdateAttendance(id: Long, checkInAt: Long, checkOutAt: Long?, note: String) {
        viewModelScope.launch { repository.ownerUpdateAttendance(id, checkInAt, checkOutAt, note) }
    }

    fun signIn(login: String, password: String) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(loading = true, error = null)
            supabase.signInWithPassword(login, password).fold(
                onSuccess = { role ->
                    repository.refreshFromCloud()
                    startRealtime()
                    _authState.value = _authState.value.copy(loading = false, role = role.toAppRole())
                    if (role == CloudRole.Owner) repository.syncPending()
                },
                onFailure = { error ->
                    _authState.value = _authState.value.copy(
                        loading = false,
                        error = error.message ?: "Could not sign in. Check your credentials.",
                    )
                },
            )
        }
    }

    fun signInWithGoogle() {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(loading = true, error = null)
            supabase.signInWithGoogle().fold(
                onSuccess = {
                    _authState.value = _authState.value.copy(
                        loading = false,
                        error = "Complete Google sign-in in the browser, then return to Forge Gym.",
                    )
                },
                onFailure = { error -> _authState.value = _authState.value.copy(loading = false, error = error.message) },
            )
        }
    }

    fun preview(role: AppRole) {
        _authState.value = _authState.value.copy(role = role, error = null)
    }

    fun logout() {
        viewModelScope.launch {
            supabase.signOut()
            _authState.value = AuthUiState(configured = supabase.isConfigured)
        }
    }

    private suspend fun refreshCloudRole() {
        runCatching { supabase.resolveRole() }.fold(
            onSuccess = { role ->
                repository.refreshFromCloud()
                startRealtime()
                _authState.value = _authState.value.copy(loading = false, role = role.toAppRole(), error = null)
                if (role == CloudRole.Owner) repository.syncPending()
            },
            onFailure = { error -> _authState.value = _authState.value.copy(loading = false, error = error.message) },
        )
    }

    private fun CloudRole.toAppRole() = when (this) {
        CloudRole.Owner -> AppRole.Owner
        CloudRole.Member -> AppRole.Member
    }

    private fun startRealtime() {
        if (realtimeJob?.isActive == true) return
        realtimeJob = viewModelScope.launch {
            supabase.listenForDataChanges { repository.refreshFromCloud() }
        }
    }

    class Factory(
        private val repository: GymRepository,
        private val supabase: SupabaseBackend,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = GymViewModel(repository, supabase) as T
    }
}
