package com.tunawicara.app.presentation.profil

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunawicara.app.data.model.User
import com.tunawicara.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val error: String? = null,
    val message: String? = null
)

@HiltViewModel
class ProfilViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val user = authRepository.getCurrentUser()
            if (user != null) {
                _uiState.update { it.copy(isLoading = false, user = user) }
            } else {
                _uiState.update { it.copy(isLoading = false, error = "User not found") }
            }
        }
    }

    fun updateProfile(
        username: String,
        fullName: String,
        birthDate: String,
        phoneNumber: String,
        photoUri: Uri?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, message = null) }
            
            val result = authRepository.updateUserProfile(
                fullName = fullName,
                username = username,
                birthDate = birthDate,
                phoneNumber = phoneNumber,
                photoUri = photoUri
            )
            
            result.onSuccess { updatedUser ->
                _uiState.update { 
                    it.copy(
                        isLoading = false, 
                        user = updatedUser,
                        message = "Profil berhasil diperbarui"
                    ) 
                }
            }.onFailure { exception ->
                _uiState.update { 
                    it.copy(
                        isLoading = false, 
                        error = exception.message ?: "Gagal memperbarui profil"
                    ) 
                }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    fun logout() {
        authRepository.logout()
        // Navigation logic is handled in the UI based on auth state
    }
}
