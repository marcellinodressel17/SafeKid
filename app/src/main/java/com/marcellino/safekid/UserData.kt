package com.marcellino.safekid

import com.google.firebase.Timestamp

data class UserData(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "",
    val createdAt: Timestamp? = null
)