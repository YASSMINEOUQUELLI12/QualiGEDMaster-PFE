package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import com.qualiged.metadata.modelsmanager.entity.MmPropertyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MmPropertyRepository extends JpaRepository<MmPropertyEntity, Long> {

    Page<MmPropertyEntity> findByOwnerTypeAndOwnerId(MmPropertyOwnerType ownerType, Long ownerId, Pageable pageable);

    List<MmPropertyEntity> findByOwnerTypeAndOwnerIdOrderByDisplayOrderAsc(MmPropertyOwnerType ownerType, Long ownerId);

    Optional<MmPropertyEntity> findByOwnerTypeAndOwnerIdAndCode(MmPropertyOwnerType ownerType, Long ownerId, String code);

    boolean existsByOwnerTypeAndOwnerIdAndCode(MmPropertyOwnerType ownerType, Long ownerId, String code);

    @Query("SELECT p FROM MmPropertyEntity p WHERE p.ownerType = :ot AND p.ownerId = :oid AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(p.code) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<MmPropertyEntity> search(@Param("ot") MmPropertyOwnerType ownerType, @Param("oid") Long ownerId,
                                    @Param("q") String q, Pageable pageable);
}
