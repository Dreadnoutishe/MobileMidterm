package com.example.marscolonymanager.model

internal const val MAX_FIELD_NOTE_LENGTH = 500

internal data class FieldNote(val photo: MarsPhoto, val note: String)

internal data class Notebook(val userId: String? = null, val notes: List<FieldNote> = emptyList())
