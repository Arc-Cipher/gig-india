package com.gigindia.app.files.repository;

import com.gigindia.app.files.domain.FileAsset;
import com.gigindia.app.files.domain.FileCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileAssetRepository extends JpaRepository<FileAsset, Long> {

    List<FileAsset> findByOwnerUserIdAndCategoryOrderByCreatedAtAsc(Long ownerUserId, FileCategory category);

    List<FileAsset> findByGigIdAndCategoryOrderByCreatedAtAsc(Long gigId, FileCategory category);

    List<FileAsset> findByOrderIdAndCategoryOrderByCreatedAtAsc(Long orderId, FileCategory category);

    long countByOwnerUserIdAndCategory(Long ownerUserId, FileCategory category);

    long countByGigIdAndCategory(Long gigId, FileCategory category);

    long countByOrderIdAndCategory(Long orderId, FileCategory category);

    Optional<FileAsset> findFirstByOwnerUserIdAndCategory(Long ownerUserId, FileCategory category);
}
