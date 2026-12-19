package com.example.data.model

data class WorldCity(
    val id: String,
    val name: String,
    val country: String,
    val timeZoneId: String,
    val isPinned: Boolean = false
)
