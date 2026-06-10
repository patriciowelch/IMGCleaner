package com.imgcleaner.domain.usecase

import com.imgcleaner.data.model.MediaItem
import com.imgcleaner.data.repository.MediaRepository
import javax.inject.Inject

class GetMediaItemsUseCase @Inject constructor(
    private val mediaRepository: MediaRepository
) {
    suspend operator fun invoke(offset: Int, excludeIds: Set<Long> = emptySet()): List<MediaItem> =
        mediaRepository.getMediaPage(offset, excludeIds)

    suspend fun getTotalCount(excludeIds: Set<Long> = emptySet()): Int =
        mediaRepository.getTotalCount(excludeIds)
}
