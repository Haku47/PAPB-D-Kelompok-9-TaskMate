package com.example.taskmate.data.remote

import com.example.taskmate.data.model.UserAccount
import com.example.taskmate.data.remote.dto.UserDto
import com.example.taskmate.data.remote.dto.UsernameReservationDto
import com.example.taskmate.data.remote.dto.toDto
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

// Remote Data Source Firebase Auth & Cloud Firestore
class UserRemoteDataSource(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    val currentFirebaseUser get() = auth.currentUser

    // Cek ketersediaan username di Firestore
    suspend fun isUsernameAvailable(username: String): Boolean {
        val usernameKey = username.trim().lowercase()
        if (usernameKey.isBlank()) return false
        return try {
            val doc = firestore.collection("usernames").document(usernameKey).get().await()
            !doc.exists()
        } catch (_: Exception) {
            // Jika offline atau error jaringan, lempar exception agar bisa ditangani
            throw IllegalStateException("Gagal memeriksa ketersediaan nama pengguna di cloud.")
        }
    }

    // Daftar akun baru ke Firebase Auth + simpan profil ke Firestore
    suspend fun register(
        username: String,
        email: String,
        password: String,
        fullName: String
    ): Result<UserAccount> {
        val trimmedEmail = email.trim()
        val trimmedUsername = username.trim()
        val usernameKey = trimmedUsername.lowercase()

        // Cek username di Firestore dulu
        try {
            val usernameDoc = firestore.collection("usernames").document(usernameKey).get().await()
            if (usernameDoc.exists()) {
                return Result.failure(IllegalArgumentException("Username '$trimmedUsername' sudah digunakan oleh akun lain."))
            }
        } catch (e: Exception) {
            if (e is IllegalArgumentException) return Result.failure(e)
            return Result.failure(Exception("Koneksi gagal saat memeriksa ketersediaan username: ${e.localizedMessage}"))
        }

        // Buat akun Firebase Auth
        val authResult = try {
            auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val firebaseUser = authResult.user
            ?: return Result.failure(IllegalStateException("Firebase Auth gagal menghasilkan objek pengguna."))
        val uid = firebaseUser.uid

        // Set display name di Firebase Auth
        try {
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName.ifBlank { trimmedUsername })
                .build()
            firebaseUser.updateProfile(profileUpdates).await()
        } catch (_: Exception) {
            // Non-fatal, lanjutkan penyimpanan Firestore
        }

        val now = System.currentTimeMillis()
        val userDto = UserDto(
            uid = uid,
            username = trimmedUsername,
            email = trimmedEmail,
            fullName = fullName.ifBlank { trimmedUsername },
            createdAt = now,
            updatedAt = now
        )

        val reservationDto = UsernameReservationDto(
            uid = uid,
            email = trimmedEmail,
            reservedAt = now
        )

        // Simpan profil & reservasi username sekaligus via batch
        return try {
            val batch = firestore.batch()
            val userRef = firestore.collection("users").document(uid)
            val usernameRef = firestore.collection("usernames").document(usernameKey)

            batch.set(userRef, userDto.toMap())
            batch.set(usernameRef, reservationDto.toMap())
            batch.commit().await()

            Result.success(userDto.toDomain())
        } catch (e: Exception) {
            // Hapus akun Auth kalau simpan Firestore gagal
            try {
                firebaseUser.delete().await()
            } catch (_: Exception) {}
            Result.failure(Exception("Gagal menyimpan profil ke Firestore: ${e.localizedMessage}"))
        }
    }

    // Login pakai email atau username (kalau username, cari emailnya di Firestore)
    suspend fun login(
        identifier: String,
        password: String
    ): Result<UserAccount> {
        val trimmedIdentifier = identifier.trim()
        val resolvedEmail: String

        // Jika identifier bukan format email, cari email dari Firestore `usernames`
        if (!trimmedIdentifier.contains("@")) {
            val usernameKey = trimmedIdentifier.lowercase()
            try {
                val usernameDoc = firestore.collection("usernames").document(usernameKey).get().await()
                if (!usernameDoc.exists()) {
                    return Result.failure(IllegalArgumentException("Username '$trimmedIdentifier' tidak ditemukan."))
                }
                val foundEmail = usernameDoc.getString("email")
                if (foundEmail.isNullOrBlank()) {
                    return Result.failure(IllegalArgumentException("Data akun untuk username ini tidak valid."))
                }
                resolvedEmail = foundEmail
            } catch (e: Exception) {
                if (e is IllegalArgumentException) return Result.failure(e)
                return Result.failure(Exception("Gagal memverifikasi username ke server: ${e.localizedMessage}"))
            }
        } else {
            resolvedEmail = trimmedIdentifier
        }

        // Lakukan autentikasi Firebase
        val authResult = try {
            auth.signInWithEmailAndPassword(resolvedEmail, password).await()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val firebaseUser = authResult.user
            ?: return Result.failure(IllegalStateException("Pengguna tidak ditemukan."))
        val uid = firebaseUser.uid

        // Ambil profil dari Firestore
        return try {
            val userDoc = firestore.collection("users").document(uid).get().await()
            if (userDoc.exists() && userDoc.data != null) {
                val userDto = UserDto.fromMap(userDoc.data!!)
                Result.success(userDto.toDomain())
            } else {
                // Fallback: Jika profil Firestore belum ada, buat dari data FirebaseUser
                val fallbackUser = UserAccount(
                    uid = uid,
                    username = firebaseUser.displayName ?: resolvedEmail.substringBefore("@"),
                    email = resolvedEmail,
                    fullName = firebaseUser.displayName ?: ""
                )
                // Buat dokumen di Firestore
                firestore.collection("users").document(uid).set(fallbackUser.toDto().toMap()).await()
                Result.success(fallbackUser)
            }
        } catch (e: Exception) {
            // Jika gagal mengambil dari Firestore (misal kendala jaringan sementara), fallback ke objek Firebase Auth
            val fallbackUser = UserAccount(
                uid = uid,
                username = firebaseUser.displayName ?: resolvedEmail.substringBefore("@"),
                email = resolvedEmail,
                fullName = firebaseUser.displayName ?: ""
            )
            Result.success(fallbackUser)
        }
    }

    // Ambil profil user dari Firestore
    suspend fun fetchUserProfile(uid: String): Result<UserAccount> {
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            if (doc.exists() && doc.data != null) {
                Result.success(UserDto.fromMap(doc.data!!).toDomain())
            } else {
                Result.failure(NoSuchElementException("Profil pengguna tidak ditemukan di Firestore."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Kirim email reset password via Firebase Auth
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val trimmedEmail = email.trim()
        return try {
            auth.sendPasswordResetEmail(trimmedEmail).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }
}
