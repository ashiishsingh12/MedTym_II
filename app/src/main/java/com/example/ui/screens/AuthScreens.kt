package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.auth.UserRegistrationForm
import com.example.data.auth.UsernameAvailability
import com.example.data.auth.checkUsernameAvailability
import com.example.data.auth.isValidUsernameFormat
import com.example.data.auth.loginWithUsername
import com.example.data.auth.normalizeUsername
import com.example.data.auth.registerWithUsername
import com.example.model.GenderOption
import com.example.model.formatDateKeyDmy
import com.example.model.utcMillisToDateKey
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onAuthSuccess: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isSignUpMode by remember { mutableStateOf(false) }

    BackHandler(enabled = isSignUpMode) {
        isSignUpMode = false
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = if (isSignUpMode) Alignment.TopCenter else Alignment.Center
        ) {
            if (isSignUpMode) {
                RegistrationContent(
                    db = db,
                    auth = auth,
                    onBackToLogin = { isSignUpMode = false },
                    onRegistered = onAuthSuccess
                )
            } else {
                LoginContent(
                    auth = auth,
                    onOpenSignUp = { isSignUpMode = true },
                    onLoggedIn = onAuthSuccess
                )
            }
        }
    }
}

@Composable
private fun LoginContent(
    auth: FirebaseAuth,
    onOpenSignUp: () -> Unit,
    onLoggedIn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            tonalElevation = 2.dp,
            modifier = Modifier.size(92.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_medtime_foreground),
                contentDescription = "MedTym App Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
            )
        }

        Text(
            text = "MedTym",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = username,
            onValueChange = {
                if (it.length <= 30) username = it
                errorMessage = null
            },
            label = { Text("Username") },
            placeholder = { Text("Enter your username") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null
                )
            },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_username_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            label = { Text("Password") },
            placeholder = { Text("Enter password") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null
                )
            },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_password_input")
        )

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Button(
            onClick = {
                isLoading = true
                errorMessage = null
                scope.launch {
                    val result = loginWithUsername(
                        auth = auth,
                        rawUsername = username,
                        password = password
                    )
                    isLoading = false
                    result.onSuccess {
                        onLoggedIn()
                    }.onFailure { err ->
                        errorMessage = err.localizedMessage ?: "Invalid username or password."
                    }
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("login_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Login",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        OutlinedButton(
            onClick = onOpenSignUp,
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("open_signup_button")
        ) {
            Text(
                text = "New user? Sign Up",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegistrationContent(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onBackToLogin: () -> Unit,
    onRegistered: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf(UsernameAvailability.IDLE) }
    var availabilityDetail by remember { mutableStateOf<String?>(null) }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(GenderOption.MALE.displayName) }
    var dob by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showDobPicker by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Automatic debounced username availability check against Firestore
    LaunchedEffect(username) {
        val normalized = normalizeUsername(username)
        if (normalized.isEmpty()) {
            availability = UsernameAvailability.IDLE
            availabilityDetail = null
            return@LaunchedEffect
        }
        if (!isValidUsernameFormat(normalized)) {
            availability = UsernameAvailability.INVALID
            availabilityDetail = "Use 3-30 letters, numbers, or _"
            return@LaunchedEffect
        }
        availability = UsernameAvailability.CHECKING
        availabilityDetail = "Checking database..."
        delay(450)
        val checkResult = checkUsernameAvailability(db, normalized)
        if (normalizeUsername(username) == normalized) {
            checkResult.onSuccess { isAvailable ->
                if (isAvailable) {
                    availability = UsernameAvailability.AVAILABLE
                    availabilityDetail = "'$normalized' is available"
                } else {
                    availability = UsernameAvailability.TAKEN
                    availabilityDetail = "'$normalized' is not available"
                }
            }.onFailure { err ->
                availability = UsernameAvailability.ERROR
                availabilityDetail = err.localizedMessage ?: "Could not check username"
            }
        }
    }

    if (showDobPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            dob = formatDateKeyDmy(utcMillisToDateKey(selectedMillis))
                        }
                        showDobPicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onBackToLogin,
                enabled = !isSubmitting,
                modifier = Modifier.testTag("back_to_login_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Login"
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "Create Account",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Register your private MedTym profile",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Username input + availability indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = username,
                onValueChange = { raw ->
                    val filtered = raw.lowercase().filter { it.isLetterOrDigit() || it == '_' }
                    if (filtered.length <= 30) username = filtered
                    errorMessage = null
                },
                label = { Text("Username") },
                placeholder = { Text("e.g. ashish_12") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AlternateEmail,
                        contentDescription = null
                    )
                },
                singleLine = true,
                enabled = !isSubmitting,
                isError = availability == UsernameAvailability.TAKEN || availability == UsernameAvailability.INVALID,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_username_input")
            )

            OutlinedButton(
                onClick = {
                    val normalized = normalizeUsername(username)
                    if (!isValidUsernameFormat(normalized)) {
                        availability = UsernameAvailability.INVALID
                        availabilityDetail = "Use 3-30 letters, numbers, or _"
                    } else {
                        availability = UsernameAvailability.CHECKING
                        availabilityDetail = "Checking database..."
                        scope.launch {
                            val checkResult = checkUsernameAvailability(db, normalized)
                            checkResult.onSuccess { isAvailable ->
                                availability = if (isAvailable) UsernameAvailability.AVAILABLE else UsernameAvailability.TAKEN
                                availabilityDetail = if (isAvailable) "'$normalized' is available" else "'$normalized' is not available"
                            }.onFailure { err ->
                                availability = UsernameAvailability.ERROR
                                availabilityDetail = err.localizedMessage ?: "Could not check username"
                            }
                        }
                    }
                },
                enabled = !isSubmitting && username.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("check_username_button")
            ) {
                Text("Check")
            }
        }

        if (availability != UsernameAvailability.IDLE && !availabilityDetail.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .testTag("username_availability_status")
            ) {
                when (availability) {
                    UsernameAvailability.CHECKING -> {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                    UsernameAvailability.AVAILABLE -> {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Available",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    UsernameAvailability.TAKEN,
                    UsernameAvailability.INVALID,
                    UsernameAvailability.ERROR -> {
                        Icon(
                            imageVector = Icons.Filled.Cancel,
                            contentDescription = "Not available",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    UsernameAvailability.IDLE -> Unit
                }
                Text(
                    text = availabilityDetail.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = when (availability) {
                        UsernameAvailability.AVAILABLE -> MaterialTheme.colorScheme.primary
                        UsernameAvailability.TAKEN,
                        UsernameAvailability.INVALID,
                        UsernameAvailability.ERROR -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = firstName,
                onValueChange = { if (it.length <= 40) firstName = it; errorMessage = null },
                label = { Text("First Name") },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_first_name_input")
            )
            OutlinedTextField(
                value = lastName,
                onValueChange = { if (it.length <= 40) lastName = it; errorMessage = null },
                label = { Text("Last Name") },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_last_name_input")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Gender",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GenderOption.entries.forEach { option ->
                    FilterChip(
                        selected = gender.equals(option.displayName, ignoreCase = true),
                        onClick = { gender = option.displayName; errorMessage = null },
                        label = { Text(option.displayName) },
                        enabled = !isSubmitting,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = dob,
                onValueChange = { if (it.length <= 10) dob = it; errorMessage = null },
                label = { Text("DOB (dd-mm-yyyy)") },
                placeholder = { Text("01-01-1995") },
                trailingIcon = {
                    IconButton(onClick = { showDobPicker = true }, enabled = !isSubmitting) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Pick date of birth"
                        )
                    }
                },
                singleLine = true,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_dob_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 15) phone = it; errorMessage = null },
                label = { Text("Phone No") },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_phone_input")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state,
                onValueChange = { if (it.length <= 50) state = it; errorMessage = null },
                label = { Text("State") },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_state_input")
            )
            OutlinedTextField(
                value = city,
                onValueChange = { if (it.length <= 50) city = it; errorMessage = null },
                label = { Text("City") },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("register_city_input")
            )
        }

        OutlinedTextField(
            value = email,
            onValueChange = { if (it.length <= 120) email = it; errorMessage = null },
            label = { Text("Email ID") },
            singleLine = true,
            enabled = !isSubmitting,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_email_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = { Text("Password (min 6 chars)") },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            singleLine = true,
            enabled = !isSubmitting,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_password_input")
        )

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; errorMessage = null },
            label = { Text("Confirm Password") },
            singleLine = true,
            enabled = !isSubmitting,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_confirm_password_input")
        )

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = {
                if (password != confirmPassword) {
                    errorMessage = "Passwords do not match."
                    return@Button
                }
                isSubmitting = true
                errorMessage = null
                scope.launch {
                    val result = registerWithUsername(
                        db = db,
                        auth = auth,
                        form = UserRegistrationForm(
                            username = username,
                            password = password,
                            firstName = firstName,
                            lastName = lastName,
                            gender = gender,
                            dob = dob,
                            state = state,
                            city = city,
                            email = email,
                            phone = phone
                        )
                    )
                    isSubmitting = false
                    result.onSuccess {
                        onRegistered()
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Registration failed."
                        errorMessage = msg
                        if (msg.contains("not available", ignoreCase = true)) {
                            availability = UsernameAvailability.TAKEN
                            availabilityDetail = "'${normalizeUsername(username)}' is not available"
                        }
                    }
                }
            },
            enabled = !isSubmitting && availability != UsernameAvailability.TAKEN,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("register_submit_button")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Register & Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
