package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.auth.PIN_LENGTH
import com.example.data.auth.isValidPinFormat
import com.example.data.auth.updateLoginPin
import com.example.model.IndiaLocations
import com.example.model.TimeSlot
import com.example.model.UserProfile
import com.example.model.formatDateKeyDmy
import com.example.model.formatTime12h
import com.example.model.normalizePhoneDigits
import com.example.model.utcMillisToDateKey
import com.example.notifications.AlarmRingtoneManager
import com.example.ui.components.GenderDropdownField
import com.example.ui.components.MedTimePickerDialog
import com.example.ui.components.SearchableDropdownField
import com.example.ui.components.medtymOutlinedFieldColors
import com.example.ui.components.rememberSlotVisualStyle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    userProfile: UserProfile,
    accountUsername: String,
    accountEmail: String,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveSettings: (
        displayName: String,
        firstName: String,
        lastName: String,
        gender: String,
        dob: String,
        state: String,
        city: String,
        phone: String,
        morningH: Int,
        morningM: Int,
        afternoonH: Int,
        afternoonM: Int,
        eveningH: Int,
        eveningM: Int,
        nightH: Int,
        nightM: Int
    ) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit
) {
    var displayName by remember(userProfile) { mutableStateOf(userProfile.displayName) }
    var firstName by remember(userProfile) { mutableStateOf(userProfile.firstName) }
    var lastName by remember(userProfile) { mutableStateOf(userProfile.lastName) }
    var gender by remember(userProfile) { mutableStateOf(userProfile.gender) }
    var dob by remember(userProfile) { mutableStateOf(userProfile.dob) }
    var state by remember(userProfile) { mutableStateOf(userProfile.state) }
    var city by remember(userProfile) { mutableStateOf(userProfile.city) }
    var phone by remember(userProfile) { mutableStateOf(normalizePhoneDigits(userProfile.phone).take(10)) }
    val availableCities = remember(state) { IndiaLocations.citiesForState(state) }

    var morningHour by remember(userProfile) { mutableIntStateOf(userProfile.morningHour) }
    var morningMinute by remember(userProfile) { mutableIntStateOf(userProfile.morningMinute) }
    var afternoonHour by remember(userProfile) { mutableIntStateOf(userProfile.afternoonHour) }
    var afternoonMinute by remember(userProfile) { mutableIntStateOf(userProfile.afternoonMinute) }
    var eveningHour by remember(userProfile) { mutableIntStateOf(userProfile.eveningHour) }
    var eveningMinute by remember(userProfile) { mutableIntStateOf(userProfile.eveningMinute) }
    var nightHour by remember(userProfile) { mutableIntStateOf(userProfile.nightHour) }
    var nightMinute by remember(userProfile) { mutableIntStateOf(userProfile.nightMinute) }

    // Locked by default; tapping a field's edit icon unlocks only that field
    val context = LocalContext.current
    var unlockedFields by remember { mutableStateOf(emptySet<String>()) }
    var showDobPicker by remember { mutableStateOf(false) }
    var activePickerSlot by remember { mutableStateOf<TimeSlot?>(null) }
    var showRingtonePicker by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var pinUpdateMessage by remember { mutableStateOf<String?>(null) }
    var selectedRingtoneTitle by remember {
        mutableStateOf(AlarmRingtoneManager.getSelectedOption(context).title)
    }

    if (showRingtonePicker) {
        AlarmRingtonePickerDialog(
            onDismiss = { showRingtonePicker = false },
            onRingtoneSelected = { chosen ->
                selectedRingtoneTitle = chosen.title
                showRingtonePicker = false
            }
        )
    }

    if (showChangePinDialog) {
        ChangeLoginPinDialog(
            onDismiss = { showChangePinDialog = false },
            onPinUpdated = {
                showChangePinDialog = false
                pinUpdateMessage = "4-digit login PIN updated!"
            }
        )
    }

    fun toggleUnlock(fieldKey: String) {
        unlockedFields = if (fieldKey in unlockedFields) {
            unlockedFields - fieldKey
        } else {
            unlockedFields + fieldKey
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

    activePickerSlot?.let { slot ->
        val (h, m) = when (slot) {
            TimeSlot.MORNING -> morningHour to morningMinute
            TimeSlot.AFTERNOON -> afternoonHour to afternoonMinute
            TimeSlot.EVENING -> eveningHour to eveningMinute
            TimeSlot.NIGHT -> nightHour to nightMinute
        }
        MedTimePickerDialog(
            title = "Default ${slot.displayName} Time",
            initialHour = h,
            initialMinute = m,
            onDismiss = { activePickerSlot = null },
            onConfirm = { newH, newM ->
                when (slot) {
                    TimeSlot.MORNING -> {
                        morningHour = newH
                        morningMinute = newM
                    }
                    TimeSlot.AFTERNOON -> {
                        afternoonHour = newH
                        afternoonMinute = newM
                    }
                    TimeSlot.EVENING -> {
                        eveningHour = newH
                        eveningMinute = newM
                    }
                    TimeSlot.NIGHT -> {
                        nightHour = newH
                        nightMinute = newM
                    }
                }
                activePickerSlot = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .testTag("profile_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Frozen Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Profile",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap the edit icon beside any detail to update it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close profile"
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Private Cloud Account",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (accountUsername.isNotBlank()) {
                                Text(
                                    text = "@$accountUsername",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (accountEmail.isNotBlank()) {
                                Text(
                                    text = accountEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    LockedProfileTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 60) displayName = it },
                        label = "Display Name",
                        placeholder = "Patient",
                        leadingIcon = Icons.Filled.Person,
                        isUnlocked = "displayName" in unlockedFields,
                        onToggleLock = { toggleUnlock("displayName") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        testTag = "patient_name_input"
                    )

                    LockedProfileTextField(
                        value = firstName,
                        onValueChange = { if (it.length <= 40) firstName = it },
                        label = "First Name",
                        placeholder = "Enter first name",
                        leadingIcon = Icons.Filled.Person,
                        isUnlocked = "firstName" in unlockedFields,
                        onToggleLock = { toggleUnlock("firstName") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        testTag = "profile_first_name_input"
                    )

                    LockedProfileTextField(
                        value = lastName,
                        onValueChange = { if (it.length <= 40) lastName = it },
                        label = "Last Name",
                        placeholder = "Enter last name",
                        leadingIcon = Icons.Filled.Person,
                        isUnlocked = "lastName" in unlockedFields,
                        onToggleLock = { toggleUnlock("lastName") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        testTag = "profile_last_name_input"
                    )

                    val genderUnlocked = "gender" in unlockedFields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GenderDropdownField(
                            selectedGender = gender,
                            onGenderSelected = { gender = it },
                            enabled = true,
                            isLocked = !genderUnlocked,
                            leadingIcon = Icons.Filled.Badge,
                            testTag = "settings_gender_input",
                            modifier = Modifier.weight(1f)
                        )
                        FieldEditLockButton(
                            fieldLabel = "Gender",
                            isUnlocked = genderUnlocked,
                            onClick = { toggleUnlock("gender") },
                            testTag = "edit_profile_gender_button"
                        )
                    }

                    val dobUnlocked = "dob" in unlockedFields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dob,
                            onValueChange = { raw ->
                                if (dobUnlocked) {
                                    val cleaned = raw.filter { it.isDigit() || it == '-' }
                                    if (cleaned.length <= 10) dob = cleaned
                                }
                            },
                            readOnly = !dobUnlocked,
                            label = { Text("DOB (dd-mm-yyyy)") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null)
                            },
                            trailingIcon = if (dobUnlocked) {
                                {
                                    IconButton(onClick = { showDobPicker = true }) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = "Pick DOB"
                                        )
                                    }
                                }
                            } else {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Locked",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            colors = medtymOutlinedFieldColors(isLocked = !dobUnlocked),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_dob_input")
                        )
                        FieldEditLockButton(
                            fieldLabel = "Date of birth",
                            isUnlocked = dobUnlocked,
                            onClick = { toggleUnlock("dob") },
                            testTag = "edit_profile_dob_button"
                        )
                    }

                    val phoneUnlocked = "phone" in unlockedFields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { raw ->
                                if (phoneUnlocked) {
                                    val digitsOnly = raw.filter { it.isDigit() }
                                    if (digitsOnly.length <= 10) phone = digitsOnly
                                }
                            },
                            readOnly = !phoneUnlocked,
                            label = { Text("Mobile Number") },
                            prefix = { Text("+91 ") },
                            supportingText = if (phoneUnlocked) {
                                { Text("${phone.length}/10 digits") }
                            } else null,
                            leadingIcon = {
                                Icon(imageVector = Icons.Filled.Phone, contentDescription = null)
                            },
                            trailingIcon = if (!phoneUnlocked) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Locked",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = medtymOutlinedFieldColors(isLocked = !phoneUnlocked),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_phone_input")
                        )
                        FieldEditLockButton(
                            fieldLabel = "Mobile number",
                            isUnlocked = phoneUnlocked,
                            onClick = { toggleUnlock("phone") },
                            testTag = "edit_profile_phone_button"
                        )
                    }

                    val stateUnlocked = "state" in unlockedFields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                            },
                            label = "State",
                            placeholder = "Select Indian state or UT",
                            dialogTitle = "Select State / UT",
                            searchPlaceholder = "Search Indian state...",
                            emptyMessage = "No matching state found",
                            enabled = true,
                            isLocked = !stateUnlocked,
                            leadingIcon = Icons.Filled.LocationOn,
                            testTag = "settings_state_input",
                            modifier = Modifier.weight(1f)
                        )
                        FieldEditLockButton(
                            fieldLabel = "State",
                            isUnlocked = stateUnlocked,
                            onClick = { toggleUnlock("state") },
                            testTag = "edit_profile_state_button"
                        )
                    }

                    val cityUnlocked = "city" in unlockedFields
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SearchableDropdownField(
                            value = city,
                            options = availableCities,
                            onOptionSelected = { city = it },
                            label = "City",
                            placeholder = if (state.isBlank()) "Select state first" else "Select city in $state",
                            dialogTitle = if (state.isBlank()) "Select City" else "Cities in $state",
                            searchPlaceholder = "Search city...",
                            emptyMessage = "No matching city found",
                            enabled = state.isNotBlank(),
                            isLocked = !cityUnlocked,
                            leadingIcon = Icons.Filled.LocationCity,
                            testTag = "settings_city_input",
                            modifier = Modifier.weight(1f)
                        )
                        FieldEditLockButton(
                            fieldLabel = "City",
                            isUnlocked = cityUnlocked,
                            onClick = { toggleUnlock("city") },
                            testTag = "edit_profile_city_button"
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    Text(
                        text = "Default Reminder Times",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    DefaultTimeRow(
                        slot = TimeSlot.MORNING,
                        hour = morningHour,
                        minute = morningMinute,
                        onClick = { activePickerSlot = TimeSlot.MORNING }
                    )
                    DefaultTimeRow(
                        slot = TimeSlot.AFTERNOON,
                        hour = afternoonHour,
                        minute = afternoonMinute,
                        onClick = { activePickerSlot = TimeSlot.AFTERNOON }
                    )
                    DefaultTimeRow(
                        slot = TimeSlot.EVENING,
                        hour = eveningHour,
                        minute = eveningMinute,
                        onClick = { activePickerSlot = TimeSlot.EVENING }
                    )
                    DefaultTimeRow(
                        slot = TimeSlot.NIGHT,
                        hour = nightHour,
                        minute = nightMinute,
                        onClick = { activePickerSlot = TimeSlot.NIGHT }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    Text(
                        text = "Alarm Sound & Alerts",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        onClick = { showRingtonePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_alarm_ringtone_picker")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Alarm Ringtone",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = selectedRingtoneTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Change alarm ringtone",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        onClick = { showChangePinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_change_pin_dialog")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Pin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "4-Digit Login PIN",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = pinUpdateMessage ?: "Set or change your 4-digit PIN",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (pinUpdateMessage != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Change 4-digit login PIN",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alert Notifications",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (hasNotificationPermission) "Enabled" else "Permission needed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!hasNotificationPermission) {
                            TextButton(onClick = onRequestNotificationPermission) {
                                Text("Enable")
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Notifications enabled",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!canScheduleExactAlarms) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Exact Alarm Timing",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Allow exact schedule timing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onRequestExactAlarmPermission) {
                                Text("Allow")
                            }
                        }
                    }
                }

                // Frozen Bottom Bar (Always in frame)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                onSaveSettings(
                                    displayName,
                                    firstName,
                                    lastName,
                                    gender,
                                    dob,
                                    state,
                                    city,
                                    phone,
                                    morningHour,
                                    morningMinute,
                                    afternoonHour,
                                    afternoonMinute,
                                    eveningHour,
                                    eveningMinute,
                                    nightHour,
                                    nightMinute
                                )
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("save_default_times_button")
                        ) {
                            Text(if (isSaving) "Saving..." else "Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedProfileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    isUnlocked: Boolean,
    onToggleLock: () -> Unit,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { if (isUnlocked) onValueChange(it) },
            readOnly = !isUnlocked,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            leadingIcon = {
                Icon(imageVector = leadingIcon, contentDescription = null)
            },
            trailingIcon = if (!isUnlocked) {
                {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else null,
            colors = medtymOutlinedFieldColors(isLocked = !isUnlocked),
            singleLine = true,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
        FieldEditLockButton(
            fieldLabel = label,
            isUnlocked = isUnlocked,
            onClick = onToggleLock,
            testTag = "edit_$testTag"
        )
    }
}

@Composable
private fun FieldEditLockButton(
    fieldLabel: String,
    isUnlocked: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isUnlocked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            1.dp,
            if (isUnlocked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ),
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = if (isUnlocked) Icons.Filled.Check else Icons.Filled.Edit,
                contentDescription = if (isUnlocked) "Done editing $fieldLabel" else "Edit $fieldLabel",
                tint = if (isUnlocked) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DefaultTimeRow(
    slot: TimeSlot,
    hour: Int,
    minute: Int,
    onClick: () -> Unit
) {
    val style = rememberSlotVisualStyle(slot)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = style.container.copy(alpha = 0.65f),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = slot.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = formatTime12h(hour, minute),
                    style = MaterialTheme.typography.labelMedium,
                    color = style.accent
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit ${slot.displayName} time",
                    tint = style.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ChangeLoginPinDialog(
    onDismiss: () -> Unit,
    onPinUpdated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentCredential by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmNewPin by remember { mutableStateOf("") }
    var requireCurrentPrompt by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Set 4-Digit Login PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Use a 4-digit numeric PIN the next time you sign in to Medtym.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (requireCurrentPrompt) {
                    OutlinedTextField(
                        value = currentCredential,
                        onValueChange = {
                            currentCredential = it
                            errorMessage = null
                        },
                        label = { Text("Current PIN or Password") },
                        placeholder = { Text("Verify to confirm change") },
                        singleLine = true,
                        enabled = !isSaving,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        colors = medtymOutlinedFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_pin_current_input")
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
                    enabled = !isSaving,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    colors = medtymOutlinedFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_new_input")
                )

                OutlinedTextField(
                    value = confirmNewPin,
                    onValueChange = { raw ->
                        confirmNewPin = raw.filter { it.isDigit() }.take(PIN_LENGTH)
                        errorMessage = null
                    },
                    label = { Text("Confirm 4-Digit PIN") },
                    placeholder = { Text("••••") },
                    isError = confirmNewPin.isNotEmpty() && newPin != confirmNewPin,
                    singleLine = true,
                    enabled = !isSaving,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    colors = medtymOutlinedFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_confirm_input")
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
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
                    if (newPin != confirmNewPin) {
                        errorMessage = "PINs do not match."
                        return@Button
                    }
                    if (requireCurrentPrompt && currentCredential.isBlank()) {
                        errorMessage = "Enter your current PIN or password."
                        return@Button
                    }
                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val result = updateLoginPin(
                            auth = Firebase.auth,
                            newPin = newPin,
                            currentPinOrPassword = currentCredential.ifBlank { null }
                        )
                        isSaving = false
                        result.onSuccess {
                            onPinUpdated()
                        }.onFailure { err ->
                            if (err.message == "RECENT_LOGIN_REQUIRED") {
                                requireCurrentPrompt = true
                                errorMessage = "Enter your current PIN or password to verify."
                            } else {
                                errorMessage = err.localizedMessage ?: "Failed to update PIN."
                            }
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("confirm_change_pin_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text("Save PIN")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}
