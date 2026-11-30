package com.example.data.auth

import android.content.Context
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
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

private const val TAG = "MedTymAuth"
private const val LEGACY_SYNTHETIC_DOMAIN = "users.medtym.app"
private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,30}$")
private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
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
    val password: String,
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
    if (form.password.length < 6) {
        return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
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

    // Step 2: Create Firebase Auth account with user's real email & password
    val authResult = try {
        auth.createUserWithEmailAndPassword(email, form.password).await()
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

suspend fun loginWithUsernameOrEmail(
    db: FirebaseFirestore,
    auth: FirebaseAuth = Firebase.auth,
    rawIdentifier: String,
    password: String
): Result<FirebaseUser> {
    val trimmed = rawIdentifier.trim()
    if (trimmed.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please enter your username or email."))
    }
    if (password.isBlank()) {
        return Result.failure(IllegalArgumentException("Please enter your password."))
    }

    val emailToSignIn: String = if (trimmed.contains("@")) {
        val lowerEmail = trimmed.lowercase()
        if (!EMAIL_REGEX.matches(lowerEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid Email ID."))
        }
        lowerEmail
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
                return Result.failure(IllegalStateException("Invalid username or password."))
            }
            val storedEmail = snap.getString("email")?.trim()?.lowercase().orEmpty()
            if (storedEmail.isNotBlank()) {
                storedEmail
            } else {
                "$usernameLower@$LEGACY_SYNTHETIC_DOMAIN"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$usernameLower")
            return Result.failure(
                IllegalStateException(mapFirebaseError(e, "Unable to sign in. Please try again."))
            )
        }
    }

    return try {
        val result = auth.signInWithEmailAndPassword(emailToSignIn, password).await()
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
            IllegalStateException(mapFirebaseError(e, "Invalid username or password."))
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
    if (error is FirebaseAuthInvalidUserException || error is FirebaseAuthInvalidCredentialsException) {
        return "Invalid username/email or password."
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
