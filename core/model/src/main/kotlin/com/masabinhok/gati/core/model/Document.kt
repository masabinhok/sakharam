package com.masabinhok.gati.core.model

import java.time.LocalDate

/** The four papers every Nepali rider carries. */
enum class DocumentType { BILL_BOOK, LICENCE, INSURANCE, TAX }

/**
 * A reference copy of one of your papers (number, dates and photos).
 * This is NOT an official replacement: always carry the physical papers.
 */
data class Document(
    val id: Long = 0,
    val type: DocumentType,
    val number: String = "",
    val issuedOn: LocalDate? = null,
    val expiresOn: LocalDate? = null,
    val note: String = "",
)

/** A document together with its photos, ready for the UI. */
data class DocumentWithPhotos(
    val document: Document,
    val photos: List<Photo>,
)
