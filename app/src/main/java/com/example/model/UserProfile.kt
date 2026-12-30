package com.example.model

data class UserProfile(
    val id: String,
    val fullName: String,
    val email: String,
    val bio: String,
    val createdAt: Long
)
