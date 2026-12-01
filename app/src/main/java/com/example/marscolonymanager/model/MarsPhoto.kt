package com.example.marscolonymanager.model

import java.time.LocalDate

internal data class MarsPhoto(
    val id: String,
    val title: String,
    val description: String?,
    val date: LocalDate?,
    val credit: String,
    val thumbnailUrl: String?
)
