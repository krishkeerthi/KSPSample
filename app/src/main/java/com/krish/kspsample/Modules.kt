package com.krish.kspsample

import com.krish.annotations.MapTo
// The Real Domain Entity (Target)
data class UserEntity(
    val id: Int,
    val fullName: String,
    val email: String
)

// The Data Transfer Object (Source)
@MapTo(UserEntity::class)
data class UserDTO(
    val id: Int,
    val fullName: String,
    val email: String
)