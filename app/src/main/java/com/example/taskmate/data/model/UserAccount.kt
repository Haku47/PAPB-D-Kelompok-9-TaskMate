package com.example.taskmate.data.model

// Data profil user TaskMate (tanpa password)
data class UserAccount(
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val fullName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

