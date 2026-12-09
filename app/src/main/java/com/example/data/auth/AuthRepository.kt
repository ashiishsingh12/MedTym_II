package com.example.data.auth

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.OperationType
import com.example.data.buildCreateUserProfileMap
import com.example.data.handleFirestoreError
import com.example.model.FamilyMember
import com.example.model.isValidDmyDob
import com.example.model.normalizePhoneDigits
import com.example.notifications.MedicationReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthActionCodeException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val TAG = "MedTymAuth"
private const val LEGACY_SYNTHETIC_DOMAIN = "users.medtym.app"
private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,30}$")
private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
const val PIN_LENGTH = 4
const val REQUIRE_EMAIL_VERIFICATION = false

enum class UsernameAvailability {
    IDLE,
    INVALID,
    CHECKING,
    AVAILABLE,
    TAKEN,
    ERROR
}

data class UserRegistrationForm(
    val username: String,
    val pin: String,
    val firstName: String,
    val lastName: String,
    val gender: String,
    val dob: String,
    val state: String,
    val city: String,
    val email: String,
    val phone: String
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun normalizeUsername(raw: String): String = raw.trim().lowercase()

fun isValidUsernameFormat(raw: String): Boolean =
    USERNAME_REGEX.matches(normalizeUsername(raw))

fun isValidPinFormat(raw: String): Boolean =
    raw.length == PIN_LENGTH && raw.all { it.isDigit() }

internal fun derivePinAuthSecret(email: String, pin: String): String {
    val canonicalEmail = email.trim().lowercase()
    val payload = "medtym.pin.auth.v1|$canonicalEmail|${pin.trim()}"
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    val hex = digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    return "Mt1!${hex.take(32)}Az"
}

suspend fun checkUsernameAvailability(
    db: FirebaseFirestore,
    rawUsername: String
): Result<Boolean> {
    val usernameLower = normalizeUsername(rawUsername)
    if (!USERNAME_REGEX.matches(usernameLower)) {
        return Result.failure(
            IllegalArgumentException("Username must be 3-30 characters using letters, numbers, or _")
        )
    }
    val path = "usernames/$usernameLower"
    return try {
        val snapshot = db.collection("usernames").document(usernameLower).get().await()
        Result.success(!snapshot.exists())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, path)
        Result.failure(e)
    }
}

suspend fun registerWithUsername(
    db: FirebaseFirestore,
    auth: FirebaseAuth = Firebase.auth,
    form: UserRegistrationForm
): Result<FirebaseUser> {
    val usernameLower = normalizeUsername(form.username)
    if (!USERNAME_REGEX.matches(usernameLower)) {
        return Result.failure(
            IllegalArgumentException("Username must be 3-30 characters (letters, numbers, or underscore).")
        )
    }
    if (!isValidPinFormat(form.pin)) {
        return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits."))
    }
    val firstName = form.firstName.trim().take(40)
    val lastName = form.lastName.trim().take(40)
    val gender = form.gender.trim().take(20)
    val dob = form.dob.trim().take(20)
    val state = form.state.trim().take(50)
    val city = form.city.trim().take(50)
    val email = form.email.trim().lowercase().take(120)
    val phone = normalizePhoneDigits(form.phone).take(20)

    if (firstName.isEmpty()) {
        return Result.failure(IllegalArgumentException("First Name is required."))
    }
    if (lastName.isEmpty()) {
        return Result.failure(IllegalArgumentException("Last Name is required."))
    }
    if (gender.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please select Gender."))
    }
    if (!isValidDmyDob(dob)) {
        return Result.failure(IllegalArgumentException("Enter valid Date of Birth in dd-mm-yyyy format."))
    }
    if (state.isEmpty()) {
        return Result.failure(IllegalArgumentException("State is required."))
    }
    if (city.isEmpty()) {
        return Result.failure(IllegalArgumentException("City is required."))
    }
    if (email.isEmpty() || !EMAIL_REGEX.matches(email)) {
        return Result.failure(IllegalArgumentException("Enter a valid Email ID."))
    }
    if (phone.length != 10) {
        return Result.failure(IllegalArgumentException("Enter a valid 10-digit Mobile Number."))
    }

    // Step 1: Verify username availability in Firestore before creating Firebase Auth account
    val availabilityResult = checkUsernameAvailability(db, usernameLower)
    if (availabilityResult.isFailure) {
        val err = availabilityResult.exceptionOrNull()
        return Result.failure(
            IllegalStateException(
                mapFirebaseError(err, "Unable to verify username availability in Firestore.")
            )
        )
    }
    if (availabilityResult.getOrDefault(false).not()) {
        return Result.failure(
            IllegalStateException("Username '$usernameLower' is not available. Please choose another.")
        )
    }

    // Step 2: Create Firebase Auth account with user's email & PIN-derived verifier
    val derivedAuthSecret = derivePinAuthSecret(email, form.pin)
    val authResult = try {
        auth.createUserWithEmailAndPassword(email, derivedAuthSecret).await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthUserCollisionException) {
        return Result.failure(
            IllegalStateException("This Email ID is already registered. Please log in instead.")
        )
    } catch (e: Exception) {
        Log.w(TAG, "Auth registration failed", e)
        return Result.failure(
            IllegalStateException(mapFirebaseError(e, "Registration failed. Please try again."))
        )
    }

    val user = authResult.user
        ?: return Result.failure(IllegalStateException("Registration failed to create user session."))
    val uid = user.uid
    val fullName = listOf(firstName, lastName).filter { it.isNotEmpty() }.joinToString(" ").take(80)

    // Step 3: Reserve username + save user profile + seed default family members in Firestore
    return try {
        val batch = db.batch()
        batch.set(
            db.collection("usernames").document(usernameLower),
            mapOf(
                "userId" to uid,
                "username" to usernameLower,
                "email" to email,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(uid),
            buildCreateUserProfileMap(
                userId = uid,
                username = usernameLower,
                displayName = fullName.ifBlank { usernameLower },
                email = email,
                firstName = firstName,
                lastName = lastName,
                gender = gender,
                dob = dob,
                state = state,
                city = city,
                phone = phone
            )
        )
        val membersCol = db.collection("users").document(uid).collection("familyMembers")
        FamilyMember.DefaultMembers.forEachIndexed { idx, member ->
            val resolvedName = if (member.id == FamilyMember.SELF_ID) firstName else member.name
            batch.set(
                membersCol.document(member.id),
                mapOf(
                    "userId" to uid,
                    "name" to resolvedName.take(40),
                    "relation" to member.relation.take(30),
                    "sortOrder" to idx.toLong(),
                    "defaultMember" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()

        runCatching {
            user.updateProfile(userProfileChangeRequest { displayName = fullName }).await()
        }

        // Step 4: Send Firebase email verification link when verification is enabled
        if (REQUIRE_EMAIL_VERIFICATION) {
            try {
                user.sendEmailVerification().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Initial sendEmailVerification failed (user can resend)", e)
            }
        }

        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        withContext(NonCancellable) {
            runCatching { user.delete().await() }
            runCatching { auth.signOut() }
        }
        Result.failure(
            IllegalStateException(
                mapFirebaseError(e, "Failed to save profile to Firestore. Please try again.")
            )
        )
    }
}

private suspend fun resolveEmailForIdentifier(
    db: FirebaseFirestore,
    rawIdentifier: String
): Result<String> {
    val trimmed = rawIdentifier.trim().take(120)
    if (trimmed.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please enter your username or email."))
    }
    return if (trimmed.contains("@")) {
        val lowerEmail = trimmed.lowercase()
        if (!EMAIL_REGEX.matches(lowerEmail)) {
            Result.failure(IllegalArgumentException("Enter a valid Email ID."))
        } else {
            Result.success(lowerEmail)
        }
    } else {
        val usernameLower = normalizeUsername(trimmed)
        if (!USERNAME_REGEX.matches(usernameLower)) {
            return Result.failure(
                IllegalArgumentException("Enter a valid username or email address.")
            )
        }
        try {
            val snap = db.collection("usernames").document(usernameLower).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No account found for this username."))
            }
            val storedEmail = snap.getString("email")?.trim()?.lowercase().orEmpty()
            val resolved = if (storedEmail.isNotBlank()) {
                storedEmail
            } else {
                "$usernameLower@$LEGACY_SYNTHETIC_DOMAIN"
            }
            Result.success(resolved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$usernameLower")
            Result.failure(
                IllegalStateException(mapFirebaseError(e, "Unable to look up account. Please try again."))
            )
        }
    }
}

suspend fun loginWithUsernameOrEmail(
    db: FirebaseFirestore,
    auth: FirebaseAuth = Firebase.auth,
    rawIdentifier: String,
    pin: String
): Result<FirebaseUser> {
    if (pin.isBlank()) {
        return Result.failure(IllegalArgumentException("Please enter your 4-digit PIN."))
    }
    if (!isValidPinFormat(pin)) {
        return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits."))
    }

    val emailResult = resolveEmailForIdentifier(db, rawIdentifier)
    val emailToSignIn = emailResult.getOrElse {
        val mapped = if (it.message?.contains("No account found", ignoreCase = true) == true) {
            IllegalStateException("Invalid username or PIN.")
        } else {
            it
        }
        return Result.failure(mapped)
    }

    val derivedAuthSecret = derivePinAuthSecret(emailToSignIn, pin)
    return try {
        val result = auth.signInWithEmailAndPassword(emailToSignIn, derivedAuthSecret).await()
        val signedInUser = result.user
            ?: return Result.failure(IllegalStateException("Could not open user session."))
        runCatching { signedInUser.reload().await() }
        val refreshedUser = auth.currentUser ?: signedInUser
        Result.success(refreshedUser)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Sign-in failed", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Invalid username or PIN."))
        )
    }
}

internal fun extractOobCode(rawInput: String): String {
    val trimmed = rawInput.trim().take(1024)
    if (trimmed.isEmpty()) return ""
    if (trimmed.contains("oobCode=", ignoreCase = true)) {
        val parsed = runCatching { Uri.parse(trimmed).getQueryParameter("oobCode") }.getOrNull()
        if (!parsed.isNullOrBlank()) {
            return parsed.trim()
        }
    }
    return trimmed
}

suspend fun sendPinResetEmail(
    db: FirebaseFirestore,
    auth: FirebaseAuth = Firebase.auth,
    rawIdentifier: String
): Result<String> {
    val email = resolveEmailForIdentifier(db, rawIdentifier).getOrElse { return Result.failure(it) }
    if (email.endsWith("@$LEGACY_SYNTHETIC_DOMAIN")) {
        return Result.failure(
            IllegalStateException("This legacy username has no recovery email. Use Old / Temp Password instead.")
        )
    }
    return try {
        auth.sendPasswordResetEmail(email).await()
        Result.success(email)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to send PIN reset email", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Could not send reset email. Please try again."))
        )
    }
}

suspend fun confirmPinResetWithCode(
    auth: FirebaseAuth = Firebase.auth,
    rawCodeOrUrl: String,
    newPin: String
): Result<FirebaseUser> {
    val oobCode = extractOobCode(rawCodeOrUrl)
    if (oobCode.isEmpty()) {
        return Result.failure(IllegalArgumentException("Paste the reset link or code from your email."))
    }
    if (!isValidPinFormat(newPin)) {
        return Result.failure(IllegalArgumentException("New PIN must be exactly 4 digits."))
    }
    return try {
        val verifiedEmail = auth.verifyPasswordResetCode(oobCode).await().trim().lowercase()
        if (verifiedEmail.isEmpty()) {
            return Result.failure(IllegalStateException("Could not verify reset code."))
        }
        val newDerivedSecret = derivePinAuthSecret(verifiedEmail, newPin)
        auth.confirmPasswordReset(oobCode, newDerivedSecret).await()

        val signInResult = auth.signInWithEmailAndPassword(verifiedEmail, newDerivedSecret).await()
        val signedInUser = signInResult.user
            ?: return Result.failure(IllegalStateException("PIN reset succeeded, please log in."))
        runCatching { signedInUser.reload().await() }
        Result.success(auth.currentUser ?: signedInUser)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to confirm PIN reset with code", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Reset code is invalid or expired. Please request a new reset email."))
        )
    }
}

suspend fun resetPinWithCurrentCredential(
    db: FirebaseFirestore,
    auth: FirebaseAuth = Firebase.auth,
    rawIdentifier: String,
    currentCredential: String,
    newPin: String
): Result<FirebaseUser> {
    if (currentCredential.isBlank()) {
        return Result.failure(IllegalArgumentException("Enter your old or temporary password."))
    }
    if (!isValidPinFormat(newPin)) {
        return Result.failure(IllegalArgumentException("New PIN must be exactly 4 digits."))
    }
    val email = resolveEmailForIdentifier(db, rawIdentifier).getOrElse { return Result.failure(it) }
    val signInSecret = if (isValidPinFormat(currentCredential.trim())) {
        derivePinAuthSecret(email, currentCredential.trim())
    } else {
        currentCredential
    }
    val newDerivedSecret = derivePinAuthSecret(email, newPin)
    return try {
        val result = auth.signInWithEmailAndPassword(email, signInSecret).await()
        val user = result.user
            ?: return Result.failure(IllegalStateException("Could not verify your account."))
        user.updatePassword(newDerivedSecret).await()
        runCatching { user.reload().await() }
        Result.success(auth.currentUser ?: user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        Result.failure(
            IllegalArgumentException("Old or temporary password is incorrect.")
        )
    } catch (e: FirebaseAuthInvalidUserException) {
        Result.failure(
            IllegalStateException("Account not found. Please check your username or email.")
        )
    } catch (e: Exception) {
        Log.w(TAG, "Failed to reset PIN with credential", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Could not verify old/temporary password. Please try again."))
        )
    }
}

suspend fun updateLoginPin(
    auth: FirebaseAuth = Firebase.auth,
    newPin: String,
    currentPinOrPassword: String? = null
): Result<Unit> {
    if (!isValidPinFormat(newPin)) {
        return Result.failure(IllegalArgumentException("New PIN must be exactly 4 digits."))
    }
    val user = auth.currentUser
        ?: return Result.failure(IllegalStateException("Please sign in again to update your PIN."))
    val email = user.email?.trim()?.lowercase().orEmpty()
    if (email.isEmpty()) {
        return Result.failure(IllegalStateException("Account email is missing."))
    }

    val newDerivedSecret = derivePinAuthSecret(email, newPin)
    return try {
        if (!currentPinOrPassword.isNullOrBlank()) {
            val reauthSecret = if (isValidPinFormat(currentPinOrPassword)) {
                derivePinAuthSecret(email, currentPinOrPassword)
            } else {
                currentPinOrPassword
            }
            val credential = EmailAuthProvider.getCredential(email, reauthSecret)
            user.reauthenticate(credential).await()
        }
        user.updatePassword(newDerivedSecret).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthRecentLoginRequiredException) {
        Result.failure(
            IllegalStateException("RECENT_LOGIN_REQUIRED")
        )
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        Result.failure(
            IllegalArgumentException("Current PIN or password is incorrect.")
        )
    } catch (e: Exception) {
        Log.w(TAG, "Failed to update login PIN", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Unable to update login PIN. Please try again."))
        )
    }
}

suspend fun checkEmailVerified(auth: FirebaseAuth = Firebase.auth): Result<Boolean> {
    val user = auth.currentUser
        ?: return Result.failure(IllegalStateException("Session expired. Please log in again."))
    return try {
        user.reload().await()
        val verified = auth.currentUser?.isEmailVerified == true
        Result.success(verified)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to reload Firebase user", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Could not refresh verification status. Please try again."))
        )
    }
}

suspend fun resendVerificationEmail(auth: FirebaseAuth = Firebase.auth): Result<Boolean> {
    val user = auth.currentUser
        ?: return Result.failure(IllegalStateException("Session expired. Please log in again."))
    return try {
        runCatching { user.reload().await() }
        val refreshed = auth.currentUser ?: user
        if (refreshed.isEmailVerified) {
            return Result.success(true)
        }
        refreshed.sendEmailVerification().await()
        Result.success(false)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Failed to resend verification email", e)
        Result.failure(
            IllegalStateException(mapFirebaseError(e, "Could not resend verification email."))
        )
    }
}

fun signOutWithCleanup(
    appContext: Context,
    auth: FirebaseAuth = Firebase.auth,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            runCatching {
                MedicationReminderScheduler.cancelAllAlarms(appContext)
            }
            auth.signOut()
            onSignOutComplete()
        }
    }
}

private fun mapFirebaseError(error: Throwable?, fallback: String): String {
    if (error == null) return fallback
    if (error is FirebaseAuthActionCodeException) {
        return "Reset link or code is invalid or expired. Please request a new reset email."
    }
    if (error is FirebaseAuthInvalidUserException || error is FirebaseAuthInvalidCredentialsException) {
        return "Invalid username/email or PIN."
    }
    if (error is FirebaseTooManyRequestsException) {
        return "Too many requests. Please wait a moment before trying again."
    }
    if (error is FirebaseAuthException) {
        val code = error.errorCode
        if (code == "ERROR_OPERATION_NOT_ALLOWED" || code == "CONFIGURATION_NOT_FOUND") {
            return "Enable Email/Password sign-in in Firebase Console -> Authentication -> Sign-in method."
        }
    }
    val msg = error.localizedMessage ?: error.message ?: fallback
    return when {
        msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
            "Database permission denied. Ensure Firestore security rules are published in Firebase Console."
        msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ->
            "Enable Email/Password sign-in in Firebase Console -> Authentication -> Sign-in method."
        msg.contains("NOT_FOUND", ignoreCase = true) ->
            "Firestore database not found. Ensure Firestore Database is created in Firebase Console."
        else -> msg
    }
}
