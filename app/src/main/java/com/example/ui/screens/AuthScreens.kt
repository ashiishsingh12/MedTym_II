package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.auth.PIN_LENGTH
import com.example.data.auth.REQUIRE_EMAIL_VERIFICATION
import com.example.data.auth.UserRegistrationForm
import com.example.data.auth.UsernameAvailability
import com.example.data.auth.checkEmailVerified
import com.example.data.auth.checkUsernameAvailability
import com.example.data.auth.confirmPinResetWithCode
import com.example.data.auth.isValidPinFormat
import com.example.data.auth.isValidUsernameFormat
import com.example.data.auth.loginWithUsernameOrEmail
import com.example.data.auth.normalizeUsername
import com.example.data.auth.registerWithUsername
import com.example.data.auth.resendVerificationEmail
import com.example.data.auth.resetPinWithCurrentCredential
import com.example.data.auth.sendPinResetEmail
import com.example.model.IndiaLocations
import com.example.model.formatDateKeyDmy
import com.example.model.utcMillisToDateKey
import com.example.ui.components.GenderDropdownField
import com.example.ui.components.SearchableDropdownField
import com.example.ui.components.medtymOutlinedFieldColors
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onEmailVerifiedLogin: () -> Unit = {},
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
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                        )
                    )
                )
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
                    onRegistered = {}
                )
            } else {
                LoginContent(
                    db = db,
                    auth = auth,
                    onOpenSignUp = { isSignUpMode = true },
                    onEmailVerifiedLogin = onEmailVerifiedLogin
                )
            }
        }
    }
}

@Composable
fun VerifyEmailScreen(
    email: String,
    auth: FirebaseAuth,
    onEmailVerified: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isChecking by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }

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
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.MarkEmailUnread,
                            contentDescription = "Verify Your Email",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Text(
                    text = "Verify Your Email",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (email.isNotBlank()) {
                        "We sent a verification link to $email. Please open your inbox (and Spam folder), tap the verification link, and then press 'I Have Verified'."
                    } else {
                        "Please open the verification link sent to your email address, then press 'I Have Verified'."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        color = if (isErrorStatus) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isErrorStatus) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        isChecking = true
                        statusMessage = null
                        scope.launch {
                            val result = checkEmailVerified(auth)
                            isChecking = false
                            result.onSuccess { verified ->
                                if (verified) {
                                    onEmailVerified()
                                } else {
                                    isErrorStatus = true
                                    statusMessage = "Email is not verified yet. Please click the verification link in your inbox, then tap 'I Have Verified'."
                                }
                            }.onFailure { err ->
                                isErrorStatus = true
                                statusMessage = err.localizedMessage ?: "Failed to verify email status."
                            }
                        }
                    },
                    enabled = !isChecking && !isResending,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("verify_check_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MarkEmailRead,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "I Have Verified",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        isResending = true
                        statusMessage = null
                        scope.launch {
                            val result = resendVerificationEmail(auth)
                            isResending = false
                            result.onSuccess { alreadyVerified ->
                                if (alreadyVerified) {
                                    onEmailVerified()
                                } else {
                                    isErrorStatus = false
                                    statusMessage = "Verification email sent again to $email. Please check your inbox and Spam folder."
                                }
                            }.onFailure { err ->
                                isErrorStatus = true
                                statusMessage = err.localizedMessage ?: "Could not resend verification email."
                            }
                        }
                    },
                    enabled = !isChecking && !isResending,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("verify_resend_button")
                ) {
                    if (isResending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Resend Email",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                TextButton(
                    onClick = onSignOut,
                    enabled = !isChecking && !isResending,
                    modifier = Modifier.testTag("verify_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back to Login / Use Another Account")
                }
            }
        }
    }
}

@Composable
private fun LoginContent(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    onOpenSignUp: () -> Unit,
    onEmailVerifiedLogin: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var identifier by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showResetPinDialog by remember { mutableStateOf(false) }

    if (showResetPinDialog) {
        ResetPinDialog(
            db = db,
            auth = auth,
            initialIdentifier = identifier,
            onDismiss = { showResetPinDialog = false },
            onPinResetLoggedIn = { refreshedUser ->
                showResetPinDialog = false
                if (!REQUIRE_EMAIL_VERIFICATION || refreshedUser.isEmailVerified) {
                    onEmailVerifiedLogin()
                }
            }
        )
    }

    val submitLogin: () -> Unit = {
        isLoading = true
        errorMessage = null
        scope.launch {
            val result = loginWithUsernameOrEmail(
                db = db,
                auth = auth,
                rawIdentifier = identifier,
                pin = pin
            )
            isLoading = false
            result.onSuccess { refreshedUser ->
                if (!REQUIRE_EMAIL_VERIFICATION || refreshedUser.isEmailVerified) {
                    onEmailVerifiedLogin()
                }
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Invalid username/email or PIN."
            }
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
            tonalElevation = 2.dp,
            modifier = Modifier.size(92.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_medtime_foreground),
                contentDescription = "Medtym App Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
            )
        }

        Text(
            text = "Medtym",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
            value = identifier,
            onValueChange = {
                if (it.length <= 120) identifier = it
                errorMessage = null
            },
            label = { Text("Username or Email") },
            placeholder = { Text("Enter username or email") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null
                )
            },
            colors = medtymOutlinedFieldColors(),
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_username_input")
        )

        OutlinedTextField(
            value = pin,
            onValueChange = { raw ->
                val digitsOnly = raw.filter { it.isDigit() }.take(PIN_LENGTH)
                pin = digitsOnly
                errorMessage = null
            },
            label = { Text("4-Digit PIN") },
            placeholder = { Text("••••") },
            supportingText = {
                Text(
                    text = "${pin.length}/$PIN_LENGTH digits",
                    color = if (isValidPinFormat(pin)) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null
                )
            },
            trailingIcon = {
                IconButton(onClick = { pinVisible = !pinVisible }) {
                    Icon(
                        imageVector = if (pinVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (pinVisible) "Hide PIN" else "Show PIN"
                    )
                }
            },
            colors = medtymOutlinedFieldColors(),
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (!isLoading) submitLogin()
                }
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_pin_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = { showResetPinDialog = true },
                enabled = !isLoading,
                modifier = Modifier.testTag("forgot_pin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Pin,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Forgot / Reset PIN?",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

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
            onClick = submitLogin,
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
    var gender by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }
    var confirmPinVisible by remember { mutableStateOf(false) }
    var showDobPicker by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val availableCities = remember(state) { IndiaLocations.citiesForState(state) }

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
        availabilityDetail = "Checking availability..."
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
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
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
            Text(
                text = "Back to Sign in",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(enabled = !isSubmitting, onClick = onBackToLogin)
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                        tonalElevation = 2.dp,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_medtime_foreground),
                            contentDescription = "Medtym Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }

                    Text(
                        text = "Create your Medtym Account",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Enter your personal details to get started",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // 1. First Name (single row)
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { if (it.length <= 40) firstName = it; errorMessage = null },
                    label = { Text("First name") },
                    placeholder = { Text("Enter first name") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_first_name_input")
                )

                // 2. Last Name (single row)
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { if (it.length <= 40) lastName = it; errorMessage = null },
                    label = { Text("Last name") },
                    placeholder = { Text("Enter last name") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_last_name_input")
                )

                // 3. Gender Dropdown (single row)
                GenderDropdownField(
                    selectedGender = gender,
                    onGenderSelected = { selected ->
                        gender = selected
                        errorMessage = null
                    },
                    enabled = !isSubmitting,
                    leadingIcon = Icons.Filled.Badge,
                    testTag = "register_gender_input"
                )

                // 4. Date of Birth (single row)
                OutlinedTextField(
                    value = dob,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '-' }
                        if (cleaned.length <= 10) dob = cleaned
                        errorMessage = null
                    },
                    label = { Text("Date of birth (dd-mm-yyyy)") },
                    placeholder = { Text("01-01-1995") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { showDobPicker = true }, enabled = !isSubmitting) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Pick date of birth"
                            )
                        }
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_dob_input")
                )

                // 5. Mobile Number (single row, strictly max 10 digits)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }
                        if (digitsOnly.length <= 10) {
                            phone = digitsOnly
                        }
                        errorMessage = null
                    },
                    label = { Text("Mobile number") },
                    placeholder = { Text("10-digit mobile number") },
                    prefix = { Text("+91 ") },
                    supportingText = {
                        Text(
                            text = "${phone.length}/10 digits",
                            color = if (phone.length == 10) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Phone, contentDescription = null)
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_phone_input")
                )

                // 6. State (single row, searchable Indian States & UTs dropdown)
                SearchableDropdownField(
                    value = state,
                    options = IndiaLocations.allStates,
                    onOptionSelected = { selectedState ->
                        state = selectedState
                        if (city.isNotBlank() &&
                            !IndiaLocations.citiesForState(selectedState).any {
                                it.equals(city, ignoreCase = true)
                            }
                        ) {
                            city = ""
                        }
                        errorMessage = null
                    },
                    label = "State",
                    placeholder = "Select Indian state or UT",
                    dialogTitle = "Select State / UT",
                    searchPlaceholder = "Search Indian state...",
                    emptyMessage = "No matching state found",
                    enabled = !isSubmitting,
                    leadingIcon = Icons.Filled.LocationOn,
                    testTag = "register_state_input"
                )

                // 7. City (single row, searchable cities of selected state)
                SearchableDropdownField(
                    value = city,
                    options = availableCities,
                    onOptionSelected = { selectedCity ->
                        city = selectedCity
                        errorMessage = null
                    },
                    label = "City",
                    placeholder = if (state.isBlank()) "Select state first" else "Select city in $state",
                    dialogTitle = if (state.isBlank()) "Select City" else "Cities in $state",
                    searchPlaceholder = "Search city...",
                    emptyMessage = "No matching city found",
                    enabled = !isSubmitting && state.isNotBlank(),
                    supportingText = if (state.isBlank()) "Choose a state above to browse cities" else null,
                    leadingIcon = Icons.Filled.LocationCity,
                    testTag = "register_city_input"
                )

                // 8. Username (single row with inline check button & live status)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { raw ->
                            val filtered = raw.lowercase().filter { it.isLetterOrDigit() || it == '_' }
                            if (filtered.length <= 30) username = filtered
                            errorMessage = null
                        },
                        label = { Text("Choose a username") },
                        placeholder = { Text("e.g. ashish_12") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.AlternateEmail, contentDescription = null)
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    val normalized = normalizeUsername(username)
                                    if (!isValidUsernameFormat(normalized)) {
                                        availability = UsernameAvailability.INVALID
                                        availabilityDetail = "Use 3-30 letters, numbers, or _"
                                    } else {
                                        availability = UsernameAvailability.CHECKING
                                        availabilityDetail = "Checking availability..."
                                        scope.launch {
                                            val checkResult = checkUsernameAvailability(db, normalized)
                                            checkResult.onSuccess { isAvailable ->
                                                availability = if (isAvailable) {
                                                    UsernameAvailability.AVAILABLE
                                                } else {
                                                    UsernameAvailability.TAKEN
                                                }
                                                availabilityDetail = if (isAvailable) {
                                                    "'$normalized' is available"
                                                } else {
                                                    "'$normalized' is not available"
                                                }
                                            }.onFailure { err ->
                                                availability = UsernameAvailability.ERROR
                                                availabilityDetail = err.localizedMessage ?: "Could not check username"
                                            }
                                        }
                                    }
                                },
                                enabled = !isSubmitting && username.isNotBlank(),
                                modifier = Modifier.testTag("check_username_button")
                            ) {
                                Text("Check")
                            }
                        },
                        colors = medtymOutlinedFieldColors(),
                        singleLine = true,
                        enabled = !isSubmitting,
                        isError = availability == UsernameAvailability.TAKEN || availability == UsernameAvailability.INVALID,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_username_input")
                    )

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
                }

                // 9. Email ID (single row)
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 120) email = it; errorMessage = null },
                    label = { Text("Email address") },
                    placeholder = { Text("you@example.com") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Email, contentDescription = null)
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_email_input")
                )

                // 10. 4-Digit PIN (single row)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(PIN_LENGTH)
                        errorMessage = null
                    },
                    label = { Text("4-Digit PIN") },
                    placeholder = { Text("Enter 4-digit PIN") },
                    supportingText = {
                        Text(
                            text = "${pin.length}/$PIN_LENGTH digits",
                            color = if (isValidPinFormat(pin)) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Lock, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { pinVisible = !pinVisible }) {
                            Icon(
                                imageVector = if (pinVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (pinVisible) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_pin_input")
                )

                // 11. Confirm 4-Digit PIN (single row)
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(PIN_LENGTH)
                        errorMessage = null
                    },
                    label = { Text("Confirm 4-Digit PIN") },
                    placeholder = { Text("Re-enter 4-digit PIN") },
                    supportingText = {
                        Text(
                            text = if (confirmPin.isNotEmpty() && pin != confirmPin) {
                                "PINs do not match"
                            } else {
                                "${confirmPin.length}/$PIN_LENGTH digits"
                            },
                            color = if (confirmPin.isNotEmpty() && pin != confirmPin) {
                                MaterialTheme.colorScheme.error
                            } else if (isValidPinFormat(confirmPin)) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Lock, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { confirmPinVisible = !confirmPinVisible }) {
                            Icon(
                                imageVector = if (confirmPinVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (confirmPinVisible) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    colors = medtymOutlinedFieldColors(),
                    singleLine = true,
                    enabled = !isSubmitting,
                    isError = confirmPin.isNotEmpty() && pin != confirmPin,
                    visualTransformation = if (confirmPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_confirm_pin_input")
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
                        if (!isValidPinFormat(pin)) {
                            errorMessage = "Please enter a 4-digit PIN."
                            return@Button
                        }
                        if (pin != confirmPin) {
                            errorMessage = "PINs do not match."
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
                                    pin = pin,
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
                    shape = RoundedCornerShape(12.dp),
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
                            text = "Create Account",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Already have an account?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onBackToLogin,
                        enabled = !isSubmitting
                    ) {
                        Text("Sign in")
                    }
                }
            }
        }
    }
}

private enum class ResetPinMode {
    EMAIL_RESET,
    EXISTING_OR_TEMP_PASSWORD
}

@Composable
private fun ResetPinDialog(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    initialIdentifier: String,
    onDismiss: () -> Unit,
    onPinResetLoggedIn: (com.google.firebase.auth.FirebaseUser) -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(ResetPinMode.EMAIL_RESET) }
    var identifier by remember { mutableStateOf(initialIdentifier) }
    var currentOrTempPassword by remember { mutableStateOf("") }
    var currentPassVisible by remember { mutableStateOf(false) }
    var resetLinkOrCode by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isWorking by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        title = { Text("Reset 4-Digit PIN") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == ResetPinMode.EMAIL_RESET,
                        onClick = {
                            mode = ResetPinMode.EMAIL_RESET
                            errorMessage = null
                        },
                        enabled = !isWorking,
                        label = { Text("Email Reset") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_pin_mode_email")
                    )
                    FilterChip(
                        selected = mode == ResetPinMode.EXISTING_OR_TEMP_PASSWORD,
                        onClick = {
                            mode = ResetPinMode.EXISTING_OR_TEMP_PASSWORD
                            errorMessage = null
                        },
                        enabled = !isWorking,
                        label = { Text("Old Password") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_pin_mode_password")
                    )
                }

                if (mode == ResetPinMode.EMAIL_RESET) {
                    Text(
                        text = "Send a reset link to your registered email, then paste the reset link/code below (or set a temporary password via the link and use Old Password).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            if (it.length <= 120) identifier = it
                            errorMessage = null
                        },
                        label = { Text("Username or Email") },
                        placeholder = { Text("Enter username or email") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                        },
                        singleLine = true,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        colors = medtymOutlinedFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_pin_identifier_input")
                    )

                    OutlinedButton(
                        onClick = {
                            isWorking = true
                            errorMessage = null
                            infoMessage = null
                            scope.launch {
                                val res = sendPinResetEmail(
                                    db = db,
                                    auth = auth,
                                    rawIdentifier = identifier
                                )
                                isWorking = false
                                res.onSuccess { resolvedEmail ->
                                    infoMessage = "Reset email sent to $resolvedEmail. Check Inbox or Spam."
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Failed to send reset email."
                                }
                            }
                        },
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("send_pin_reset_email_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Reset Email")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    OutlinedTextField(
                        value = resetLinkOrCode,
                        onValueChange = {
                            if (it.length <= 1024) resetLinkOrCode = it
                            errorMessage = null
                        },
                        label = { Text("Reset Link or Code") },
                        placeholder = { Text("Paste link or code from email") },
                        singleLine = true,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        colors = medtymOutlinedFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_pin_code_input")
                    )
                } else {
                    Text(
                        text = "Enter your old password (or temporary password from reset email) to switch directly to a new 4-digit PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            if (it.length <= 120) identifier = it
                            errorMessage = null
                        },
                        label = { Text("Username or Email") },
                        placeholder = { Text("Enter username or email") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Person, contentDescription = null)
                        },
                        singleLine = true,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(12.dp),
                        colors = medtymOutlinedFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_pin_identifier_input")
                    )

                    OutlinedTextField(
                        value = currentOrTempPassword,
                        onValueChange = {
                            currentOrTempPassword = it
                            errorMessage = null
                        },
                        label = { Text("Old or Temporary Password") },
                        placeholder = { Text("Enter existing password") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Lock, contentDescription = null)
                        },
                        trailingIcon = {
                            IconButton(onClick = { currentPassVisible = !currentPassVisible }) {
                                Icon(
                                    imageVector = if (currentPassVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (currentPassVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        singleLine = true,
                        enabled = !isWorking,
                        visualTransformation = if (currentPassVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = medtymOutlinedFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_pin_old_password_input")
                    )
                }

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { raw ->
                        newPin = raw.filter { it.isDigit() }.take(PIN_LENGTH)
                        errorMessage = null
                    },
                    label = { Text("New 4-Digit PIN") },
                    placeholder = { Text("••••") },
                    supportingText = { Text("${newPin.length}/$PIN_LENGTH digits") },
                    singleLine = true,
                    enabled = !isWorking,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    colors = medtymOutlinedFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_pin_new_input")
                )

                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = raw.filter { it.isDigit() }.take(PIN_LENGTH)
                        errorMessage = null
                    },
                    label = { Text("Confirm 4-Digit PIN") },
                    placeholder = { Text("••••") },
                    isError = confirmPin.isNotEmpty() && newPin != confirmPin,
                    singleLine = true,
                    enabled = !isWorking,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    colors = medtymOutlinedFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_pin_confirm_input")
                )

                infoMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                errorMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isValidPinFormat(newPin)) {
                        errorMessage = "Enter a 4-digit numeric PIN."
                        return@Button
                    }
                    if (newPin != confirmPin) {
                        errorMessage = "PINs do not match."
                        return@Button
                    }
                    isWorking = true
                    errorMessage = null
                    scope.launch {
                        val res = if (mode == ResetPinMode.EMAIL_RESET) {
                            confirmPinResetWithCode(
                                auth = auth,
                                rawCodeOrUrl = resetLinkOrCode,
                                newPin = newPin
                            )
                        } else {
                            resetPinWithCurrentCredential(
                                db = db,
                                auth = auth,
                                rawIdentifier = identifier,
                                currentCredential = currentOrTempPassword,
                                newPin = newPin
                            )
                        }
                        isWorking = false
                        res.onSuccess { user ->
                            onPinResetLoggedIn(user)
                        }.onFailure { err ->
                            errorMessage = err.localizedMessage ?: "PIN reset failed."
                        }
                    }
                },
                enabled = !isWorking,
                modifier = Modifier.testTag("confirm_reset_pin_button")
            ) {
                if (isWorking) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text("Reset PIN")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isWorking
            ) {
                Text("Cancel")
            }
        }
    )
}


