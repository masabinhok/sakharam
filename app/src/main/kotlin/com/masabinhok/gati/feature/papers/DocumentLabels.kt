package com.masabinhok.gati.feature.papers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.masabinhok.gati.R
import com.masabinhok.gati.core.model.DocumentType

@Composable
fun DocumentType.label(): String = stringResource(
    when (this) {
        DocumentType.BILL_BOOK -> R.string.doc_bill_book
        DocumentType.LICENCE -> R.string.doc_licence
        DocumentType.INSURANCE -> R.string.doc_insurance
        DocumentType.TAX -> R.string.doc_tax
    },
)

@Composable
fun DocumentType.hint(): String = stringResource(
    when (this) {
        DocumentType.BILL_BOOK -> R.string.doc_bill_book_hint
        DocumentType.LICENCE -> R.string.doc_licence_hint
        DocumentType.INSURANCE -> R.string.doc_insurance_hint
        DocumentType.TAX -> R.string.doc_tax_hint
    },
)

val DocumentType.icon: ImageVector
    get() = when (this) {
        DocumentType.BILL_BOOK -> Icons.AutoMirrored.Rounded.MenuBook
        DocumentType.LICENCE -> Icons.Rounded.Badge
        DocumentType.INSURANCE -> Icons.Rounded.Shield
        DocumentType.TAX -> Icons.AutoMirrored.Rounded.ReceiptLong
    }
