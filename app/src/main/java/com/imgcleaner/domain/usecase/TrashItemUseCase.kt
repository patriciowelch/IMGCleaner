package com.imgcleaner.domain.usecase

import com.imgcleaner.data.model.MediaItem
import com.imgcleaner.data.repository.TrashRepository
import javax.inject.Inject

class TrashItemUseCase @Inject constructor(
    private val trashRepository: TrashRepository
) {
    suspend operator fun invoke(item: MediaItem) = trashRepository.addToTrash(item)
}
