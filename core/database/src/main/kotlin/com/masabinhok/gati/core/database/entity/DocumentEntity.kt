package com.masabinhok.gati.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masabinhok.gati.core.model.Document
import com.masabinhok.gati.core.model.DocumentType
import java.time.LocalDate

/** The `document` table: one row per paper type (unique). */
@Entity(tableName = "document", indices = [Index("type", unique = true)])
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val number: String,
    val issuedEpochDay: Long?,
    val expiresEpochDay: Long?,
    val note: String,
)

fun DocumentEntity.asModel() = Document(
    id = id,
    type = DocumentType.valueOf(type),
    number = number,
    issuedOn = issuedEpochDay?.let(LocalDate::ofEpochDay),
    expiresOn = expiresEpochDay?.let(LocalDate::ofEpochDay),
    note = note,
)

fun Document.toEntity() = DocumentEntity(
    id = id,
    type = type.name,
    number = number,
    issuedEpochDay = issuedOn?.toEpochDay(),
    expiresEpochDay = expiresOn?.toEpochDay(),
    note = note,
)
