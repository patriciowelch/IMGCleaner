package com.imgcleaner.domain.usecase

import com.imgcleaner.data.db.TrashEntity
import com.imgcleaner.data.repository.TrashRepository
import javax.inject.Inject

class RestoreItemUseCase @Inject constructor(
    private val trashRepository: TrashRepository
) {
    suspend operator fun invoke(entity: TrashEntity) = trashRepository.restoreItem(entity)
    suspend fun restoreAll() = trashRepository.restoreAll()
}
