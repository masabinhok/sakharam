package com.masabinhok.gati.core.data

import android.content.Context
import com.masabinhok.gati.core.database.dao.PhotoDao
import com.masabinhok.gati.core.database.dao.PlaceDao
import com.masabinhok.gati.core.database.entity.PackingItemEntity
import com.masabinhok.gati.core.database.entity.asModel
import com.masabinhok.gati.core.database.entity.toEntity
import com.masabinhok.gati.core.model.DefaultPacking
import com.masabinhok.gati.core.model.Difficulty
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.core.model.Memory
import com.masabinhok.gati.core.model.PackingItem
import com.masabinhok.gati.core.model.Photo
import com.masabinhok.gati.core.model.PhotoOwner
import com.masabinhok.gati.core.model.Place
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

/** Your ride bucket list, packing lists and memories. */
@Singleton
class PlaceRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: PlaceDao,
    private val photoDao: PhotoDao,
    private val photoRepository: PhotoRepository,
    private val settings: SettingsRepository,
) {
    val places: Flow<List<Place>> = dao.observeAll().map { list -> list.map { it.asModel() } }
    val memories: Flow<List<Memory>> = dao.observeMemories().map { list -> list.map { it.asModel() } }

    fun place(id: Long): Flow<Place> = dao.observe(id).filterNotNull().map { it.asModel() }
    fun packing(placeId: Long): Flow<List<PackingItem>> = dao.observePacking(placeId).map { list -> list.map { it.asModel() } }

    /** Saves a place. A brand-new place gets the default packing list. */
    suspend fun save(place: Place): Long {
        val isNew = place.id == 0L
        val id = dao.upsert(place.toEntity()).let { if (isNew) it else place.id }
        if (isNew) dao.insertPacking(DefaultPacking.items.map { PackingItemEntity(0, id, it, false) })
        return id
    }

    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun setCover(placeId: Long, photoId: Long?) = dao.setCover(placeId, photoId)

    suspend fun addPacking(placeId: Long, text: String) = dao.insertPacking(listOf(PackingItemEntity(0, placeId, text, false)))
    suspend fun togglePacking(item: PackingItem) = dao.updatePacking(item.copy(checked = !item.checked).toEntity())
    suspend fun deletePacking(id: Long) = dao.deletePacking(id)
    suspend fun resetPacking(placeId: Long) = dao.resetPacking(placeId)

    /** "Mark visited": saves the memory and its photos, and ticks the place as visited. */
    suspend fun saveMemory(memory: Memory, photoUris: List<android.net.Uri>): Long {
        val id = dao.upsertMemory(memory.toEntity()).let { if (memory.id == 0L) it else memory.id }
        if (photoUris.isNotEmpty()) photoRepository.add(PhotoOwner.MEMORY, id, photoUris)
        dao.setVisited(memory.placeId, true)
        return id
    }

    suspend fun deleteMemory(id: Long) = dao.deleteMemory(id)

    fun memoryPhotos(): Flow<List<Photo>> = photoRepository.observeAll(PhotoOwner.MEMORY)
    fun placePhotos(): Flow<List<Photo>> = photoRepository.observeAll(PhotoOwner.PLACE)

    /**
     * Imports assets/seed/places.json once per version. Format: a JSON object
     * `{"version": 1, "places": [{"name": "...", "lat": 27.7, "lng": 85.3,
     * "difficulty": "EASY|MEDIUM|HARD|OFFROAD", "distanceKm": 22, "notes": "", "guide": ""}]}`.
     * Places you already have (same name) are skipped.
     */
    suspend fun importSeedIfNeeded() = withContext(Dispatchers.IO) {
        val json = runCatching { context.assets.open("seed/places.json").bufferedReader().use { it.readText() } }.getOrNull() ?: return@withContext
        val root = runCatching { org.json.JSONObject(json) }.getOrNull() ?: return@withContext
        val version = root.optInt("version", 0)
        if (version <= settings.placesSeedVersion()) return@withContext
        val existing = dao.observeAll().first().map { it.name.lowercase() }.toSet()
        val array: JSONArray = root.optJSONArray("places") ?: JSONArray()
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val name = o.optString("name").trim()
            if (name.isEmpty() || name.lowercase() in existing) continue
            val lat = o.optDouble("lat").takeUnless(Double::isNaN)
            val lng = o.optDouble("lng").takeUnless(Double::isNaN)
            save(
                Place(
                    name = name,
                    location = if (lat != null && lng != null) LatLng(lat, lng) else null,
                    difficulty = runCatching { Difficulty.valueOf(o.optString("difficulty", "EASY").uppercase()) }.getOrDefault(Difficulty.EASY),
                    distanceKm = o.optDouble("distanceKm").takeUnless(Double::isNaN),
                    notes = o.optString("notes"),
                    guide = o.optString("guide"),
                ),
            )
        }
        settings.setPlacesSeedVersion(version)
    }

    /** Built-in cover: the first photo, if any. */
    suspend fun firstPhotoId(owner: PhotoOwner, ownerId: Long): Long? =
        photoRepository.observe(owner, ownerId).first().firstOrNull()?.id
}
