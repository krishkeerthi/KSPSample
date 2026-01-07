package com.krish.kspsample
import com.krish.annotations.LogProperties

@LogProperties
data class User(
    val id: Int,
    val name: String,
    val email: String
)
