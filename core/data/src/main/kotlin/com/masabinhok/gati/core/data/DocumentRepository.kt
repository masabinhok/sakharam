package com.masabinhok.gati.core.data

import com.masabinhok.gati.core.database.dao.DocumentDao
import com.masabinhok.gati.core.database.entity.DocumentEntity
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.Document
import com.masabinhok.gati.core.model.DocumentType
import com.masabinhok.gati.core.model.DocumentWithPhotos
import com.masabinhok.gati.core.model.PhotoOwner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Your papers: bill book, licence, insurance and tax receipt.
 * There is always exactly one row per type ([ensureRows] creates them).
 */
@Singleton
class DocumentRepository @Inject constructor(
    private val documentDao: DocumentDao,
    private val photoRepository: PhotoRepository,
) {
    /** All four papers with their photos, in a fixed order. */
    val documents: Flow<List<DocumentWithPhotos>> =
        combine(
            documentDao.observeAll(),
            photoRepository.observeAll(PhotoOwner.DOCUMENT),
        ) { docs, photos ->
            val photosByDoc = photos.groupBy { it.ownerId }
            docs.map { it.asModel() }
                .sortedBy { it.type.ordinal }
                .map { DocumentWithPhotos(it, photosByDoc[it.id].orEmpty()) }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun document(type: DocumentType): Flow<DocumentWithPhotos> =
        documentDao.observeByType(type.name)
            .filterNotNull()
            .flatMapLatest { entity ->
                photoRepository.observe(PhotoOwner.DOCUMENT, entity.id)
                    .map { DocumentWithPhotos(entity.asModel(), it) }
            }

    /** Makes sure one empty row exists for each paper type. Safe to call often. */
    suspend fun ensureRows() {
        documentDao.insertIfMissing(
            DocumentType.entries.map {
                DocumentEntity(type = it.name, number = "", issuedEpochDay = null, expiresEpochDay = null, note = "")
            },
        )
    }

    suspend fun update(document: Document) = documentDao.update(document.toEntity())
}
