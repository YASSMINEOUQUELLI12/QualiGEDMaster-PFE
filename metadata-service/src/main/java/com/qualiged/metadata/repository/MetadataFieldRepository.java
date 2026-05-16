package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.MetadataField;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetadataFieldRepository extends JpaRepository<MetadataField, Long> {

    Optional<MetadataField> findByFieldName(String fieldName);

    boolean existsByFieldName(String fieldName);

    @Query("SELECT f FROM MetadataField f WHERE f.contentType.id = :contentTypeId ORDER BY f.displayOrder ASC")
    List<MetadataField> findByContentTypeId(@Param("contentTypeId") Long contentTypeId);

    @Query("SELECT f FROM MetadataField f WHERE f.contentType.technicalName = :contentTypeName ORDER BY f.displayOrder ASC")
    List<MetadataField> findByContentTypeTechnicalName(@Param("contentTypeName") String contentTypeName);

    @Query("SELECT f FROM MetadataField f WHERE f.contentType.id = :contentTypeId AND f.section = :section ORDER BY f.displayOrder ASC")
    List<MetadataField> findByContentTypeIdAndSection(@Param("contentTypeId") Long contentTypeId, @Param("section") String section);

    @Query("SELECT f FROM MetadataField f LEFT JOIN FETCH f.constraints WHERE f.id = :id")
    Optional<MetadataField> findByIdWithConstraints(@Param("id") Long id);

    Page<MetadataField> findByRequiredTrue(Pageable pageable);
}
