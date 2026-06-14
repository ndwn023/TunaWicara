package com.tunawicara.app.presentation.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tunawicara.app.presentation.revoice.DarkText
import com.tunawicara.app.presentation.revoice.PeachButton
import com.tunawicara.app.presentation.revoice.TurquoiseBlue

/**
 * Screen for completing user profile after Google Sign-In
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)

fun CompleteProfileScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onProfileComplete: () -> Unit
) {
    val authState by viewModel.authState.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val needsProfileCompletion by viewModel.needsProfileCompletion.collectAsState()
    val fullName by viewModel.fullName.collectAsState()
    val phoneNumber by viewModel.phoneNumber.collectAsState()
    val username by viewModel.username.collectAsState()
    val birthDate by viewModel.birthDate.collectAsState()

    // Date Picker State
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // Navigate to home when profile is already complete (returning user)
    LaunchedEffect(isLoggedIn, needsProfileCompletion) {
        if (isLoggedIn && !needsProfileCompletion) {
            onProfileComplete()
        }
    }

    // Handle profile completion after user fills the form
    LaunchedEffect(authState) {
        if (authState is AuthState.Success && !(authState as AuthState.Success).needsProfileCompletion) {
            onProfileComplete()
            viewModel.resetAuthState()
        }
    }

    // Block the form until anonymous sign-in is confirmed.
    // The form must not be shown while isLoggedIn=false — submitting without a Firebase user
    // causes "user tidak login" because firebaseAuth.currentUser is still null.
    if (!isLoggedIn) {
        if (authState is AuthState.Error) {
            // Sign-in failed (e.g. no internet) — show error with retry
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Text(
                        text = (authState as AuthState.Error).message,
                        color = Color(0xFFD32F2F),
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.signInAnonymously() },
                        colors = ButtonDefaults.buttonColors(containerColor = TurquoiseBlue)
                    ) {
                        Text("Coba Lagi")
                    }
                }
            }
        } else {
            // Idle or Loading — sign-in in progress, show spinner
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TurquoiseBlue)
            }
        }
        return
    }
    
    // Handle Date Selection
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                .format(java.util.Date(millis))
                            viewModel.updateBirthDate(date)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = TurquoiseBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal", color = TurquoiseBlue)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = TurquoiseBlue,
                    todayDateBorderColor = TurquoiseBlue,
                    todayContentColor = TurquoiseBlue
                )
            )
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))
        
        // Header
        Text(
            text = "Buat Profil",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Text(
            text = "Isi data diri Anda untuk mulai menggunakan aplikasi",
            fontSize = 16.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        // Username Field
        OutlinedTextField(
            value = username,
            onValueChange = { viewModel.updateUsername(it) },
            label = { Text("Username") },
            placeholder = { Text("Masukkan username") },
            leadingIcon = {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = TurquoiseBlue)
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TurquoiseBlue,
                cursorColor = TurquoiseBlue
            ),
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Full Name Field
        OutlinedTextField(
            value = fullName,
            onValueChange = { viewModel.updateFullName(it) },
            label = { Text("Nama Lengkap") },
            placeholder = { Text("Masukkan nama lengkap") },
            leadingIcon = {
                Icon(Icons.Default.Person, contentDescription = null, tint = TurquoiseBlue)
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TurquoiseBlue,
                cursorColor = TurquoiseBlue
            ),
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Birth Date Field (Clickable)
        OutlinedTextField(
            value = birthDate,
            onValueChange = { },
            label = { Text("Tanggal Lahir") },
            placeholder = { Text("DD/MM/YYYY") },
            leadingIcon = {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = TurquoiseBlue)
            },
            readOnly = true,
            enabled = false, // Disable typing, use click
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDatePicker = true },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TurquoiseBlue,
                cursorColor = TurquoiseBlue,
                disabledTextColor = DarkText, 
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLeadingIconColor = TurquoiseBlue,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Phone Number Field
        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { viewModel.updatePhoneNumber(it) },
            label = { Text("Nomor Telepon") },
            placeholder = { Text("08xxxxxxxxxx") },
            leadingIcon = {
                Icon(Icons.Default.Phone, contentDescription = null, tint = TurquoiseBlue)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TurquoiseBlue,
                cursorColor = TurquoiseBlue
            ),
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Error Message
        if (authState is AuthState.Error) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFEBEE)
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = (authState as AuthState.Error).message,
                    color = Color(0xFFD32F2F),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        // Save Button
        Button(
            onClick = { viewModel.completeProfile() },
            enabled = authState !is AuthState.Loading,
            colors = ButtonDefaults.buttonColors(
                containerColor = PeachButton,
                contentColor = DarkText
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            if (authState is AuthState.Loading) {
                CircularProgressIndicator(
                    color = DarkText,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(
                    text = "Simpan & Lanjutkan",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
