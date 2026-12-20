package com.dhunplay.app.providers.local

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.dhunplay.app.domain.model.LocalAudioFile
import com.dhunplay.app.domain.model.LocalGroup
import com.dhunplay.app.domain.model.LocalSortOrder
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError
import com.dhunplay.app.providers.MediaProvider
import com.dhunplay.app.providers.MetadataFetchResult
import com.dhunplay.app.providers.ProviderMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Pure Kotlin organizer for local device music sorting and grouping. */
object LocalLibraryOrganizer {

    fun sortTracks(files: List<LocalAudioFile>, order: LocalSortOrder): List<LocalAudioFile> =
        when (order) {
            LocalSortOrder.DATE_ADDED -> files.sortedByDescending { it.dateAddedSec }
            LocalSortOrder.TITLE -> files.sortedBy { it.media.title.lowercase() }
            LocalSortOrder.ARTIST -> files.sortedWith(
                compareBy({ it.media.artist.lowercase() }, { it.media.title.lowercase() })
            )
            LocalSortOrder.DURATION -> files.sortedByDescending { it.media.durationMs }
        }

    fun groupByArtist(files: List<LocalAudioFile>): List<LocalGroup> =
        files.groupBy { it.media.artist.ifBlank { "Unknown Artist" } }
            .map { (artist, list) ->
                LocalGroup(
                    name = artist,
                    trackCount = list.size,
                    artworkUrl = list.firstOrNull { !it.media.artworkUrl.isNullOrBlank() }?.media?.artworkUrl,
                    tracks = list.map { it.media }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun groupByAlbum(files: List<LocalAudioFile>): List<LocalGroup> =
        files.groupBy { it.media.album?.ifBlank { "Singles" } ?: "Singles" }
            .map { (album, list) ->
                LocalGroup(
                    name = album,
                    trackCount = list.size,
                    artworkUrl = list.firstOrNull { !it.media.artworkUrl.isNullOrBlank() }?.media?.artworkUrl,
                    tracks = list.map { it.media }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun groupByFolder(files: List<LocalAudioFile>): List<LocalGroup> =
        files.groupBy { it.folderName.ifBlank { "Internal Storage" } }
            .map { (folder, list) ->
                LocalGroup(
                    name = folder,
                    trackCount = list.size,
                    artworkUrl = list.firstOrNull { !it.media.artworkUrl.isNullOrBlank() }?.media?.artworkUrl,
                    tracks = list.map { it.media }
                )
            }
            .sortedBy { it.name.lowercase() }
}

@Singleton
class LocalMediaProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : MediaProvider {

    override val type: ProviderType = ProviderType.LOCAL

    override fun canHandle(url: String): Boolean =
        url.startsWith("content://", ignoreCase = true)

    override suspend fun resolve(url: String): MediaResult {
        val metaResult = getMetadata(url)
        return when (metaResult) {
            is MetadataFetchResult.Success -> {
                val meta = metaResult.metadata
                val item = MediaItem(
                    id = "local:${meta.externalId}",
                    provider = ProviderType.LOCAL,
                    externalId = meta.externalId,
                    mediaType = MediaType.TRACK,
                    title = meta.title,
                    artist = meta.artist,
                    album = meta.album,
                    artworkUrl = meta.artworkUrl,
                    durationMs = meta.durationMs,
                    sourceUrl = meta.canonicalUrl,
                    playbackUri = meta.canonicalUrl,
                    capabilities = PlaybackCapabilities.NATIVE_LOCAL
                )
                MediaResult.Playable(item)
            }
            is MetadataFetchResult.Error -> MediaResult.Unavailable(
                url = url,
                provider = ProviderType.LOCAL,
                error = metaResult.error
            )
        }
    }

    override suspend fun getMetadata(url: String): MetadataFetchResult = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(url) }.getOrNull()
            ?: return@withContext MetadataFetchResult.Error(ResolutionError.InvalidUrl, retryable = false)

        return@withContext runCatching {
            var displayName = "Local Audio"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        displayName = cursor.getString(idx)?.substringBeforeLast('.') ?: displayName
                    }
                }
            }
            MetadataFetchResult.Success(
                ProviderMetadata(
                    externalId = url.hashCode().toUInt().toString(16),
                    title = displayName,
                    artist = "Local File",
                    canonicalUrl = url
                )
            )
        }.getOrElse {
            MetadataFetchResult.Error(
                ResolutionError.PrivateOrUnavailable("Could not read this local audio file. Check file permissions."),
                retryable = false
            )
        }
    }

    override fun getCapabilities(media: MediaItem): PlaybackCapabilities = PlaybackCapabilities.NATIVE_LOCAL

    suspend fun scanDeviceAudio(): List<MediaItem> =
        scanDeviceAudioWithMeta().map { it.media }

    suspend fun scanDeviceAudioWithMeta(): List<LocalAudioFile> = withContext(Dispatchers.IO) {
        val items = mutableListOf<LocalAudioFile>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                } else -1

                while (cursor.moveToNext()) {
                    val audioId = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Title"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = rawAlbum?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L

                    val folderName = when {
                        bucketCol >= 0 -> cursor.getString(bucketCol)?.takeIf { it.isNotBlank() } ?: "Internal Storage"
                        dataCol >= 0 -> cursor.getString(dataCol)?.let { path -> File(path).parentFile?.name } ?: "Internal Storage"
                        else -> "Internal Storage"
                    }

                    val contentUri = ContentUris.withAppendedId(collection, audioId)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else null

                    items += LocalAudioFile(
                        media = MediaItem(
                            id = "local:$audioId",
                            provider = ProviderType.LOCAL,
                            externalId = audioId.toString(),
                            mediaType = MediaType.TRACK,
                            title = title,
                            artist = artist,
                            album = album,
                            artworkUrl = artUri,
                            durationMs = durationMs,
                            sourceUrl = contentUri.toString(),
                            playbackUri = contentUri.toString(),
                            capabilities = PlaybackCapabilities.NATIVE_LOCAL
                        ),
                        folderName = folderName,
                        dateAddedSec = dateAddedSec,
                        sizeBytes = sizeBytes
                    )
                }
            }
        }
        items
    }

    /** Browse audio files from a user-selected SAF directory tree URI. */
    suspend fun scanSafFolder(treeUri: Uri): List<MediaItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<MediaItem>()
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = cursor.getString(mimeIdx).orEmpty()
                    if (mime.startsWith("audio/")) {
                        val childId = cursor.getString(idIdx)
                        val name = cursor.getString(nameIdx)?.substringBeforeLast('.') ?: "Audio Track"
                        val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString()
                        result += MediaItem(
                            id = "local:saf:${fileUri.hashCode().toUInt().toString(16)}",
                            provider = ProviderType.LOCAL,
                            externalId = childId,
                            mediaType = MediaType.TRACK,
                            title = name,
                            artist = "Selected Folder",
                            sourceUrl = fileUri,
                            playbackUri = fileUri,
                            capabilities = PlaybackCapabilities.NATIVE_LOCAL
                        )
                    }
                }
            }
        }
        result
    }
}
