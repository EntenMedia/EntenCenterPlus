package de.entencenter.core.data.model

import kotlinx.serialization.Serializable

@Serializable
data class GalleryFolder(
    val id: String,
    val name: String,
    val path: String,
    val parentId: String?,
    val children: List<GalleryFolder> = emptyList(),
    val imageCount: Int = 0,
    val subfolderCount: Int = 0,
    val thumbnailPath: String?,
    val lastModified: Long,
    val isLoading: Boolean = false,
    val loadError: String? = null
) {

    val isRoot: Boolean get() = parentId == null
    val hasChildren: Boolean get() = children.isNotEmpty() || subfolderCount > 0
    val displayName: String get() = name.ifBlank { path.substringAfterLast("/").ifBlank { path } }

    fun copyWithLoading(isLoading: Boolean, loadError: String? = null): GalleryFolder =
        copy(isLoading = isLoading, loadError = loadError)

    fun copyWithChildren(children: List<GalleryFolder>): GalleryFolder =
        copy(
            children = children,
            subfolderCount = children.size,
            isLoading = false,
            loadError = null
        )

    fun copyWithImageCount(imageCount: Int): GalleryFolder =
        copy(imageCount = imageCount, isLoading = false, loadError = null)

    companion object {
        fun root(path: String, name: String = "Galerie", id: String = path): GalleryFolder =
            GalleryFolder(
                id = id,
                name = name,
                path = path,
                parentId = null,
                thumbnailPath = null,
                lastModified = System.currentTimeMillis()
            )
    }
}
