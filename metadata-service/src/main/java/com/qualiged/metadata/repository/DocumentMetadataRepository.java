package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.DocumentMetadata;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentMetadataRepository extends JpaRepository<DocumentMetadata, Long> {

    @Query("SELECT d FROM DocumentMetadata d WHERE d.documentId = :documentId AND d.isLatest = true")
    List<DocumentMetadata> findByDocumentId(@Param("documentId") String documentId);

    @Query("SELECT d FROM DocumentMetadata d WHERE d.documentId = :documentId AND d.fieldName = :fieldName AND d.isLatest = true")
    Optional<DocumentMetadata> findByDocumentIdAndFieldName(@Param("documentId") String documentId, @Param("fieldName") String fieldName);

    @Query("SELECT d FROM DocumentMetadata d WHERE d.documentId = :documentId AND d.isLatest = true AND d.fieldName IN :fieldNames")
    List<DocumentMetadata> findByDocumentIdAndFieldNames(@Param("documentId") String documentId, @Param("fieldNames") List<String> fieldNames);

    @Query("SELECT d FROM DocumentMetadata d WHERE d.fieldName = :fieldName AND d.value LIKE %:value% AND d.isLatest = true")
    Page<DocumentMetadata> findByFieldNameAndValueLike(@Param("fieldName") String fieldName, @Param("value") String value, Pageable pageable);

    @Query("SELECT DISTINCT d.documentId FROM DocumentMetadata d WHERE d.fieldName = :fieldName AND d.value = :value AND d.isLatest = true")
    List<String> findDocumentIdsByFieldValue(@Param("fieldName") String fieldName, @Param("value") String value);

    @Query("SELECT d FROM DocumentMetadata d WHERE d.documentId = :documentId AND d.fieldName = :fieldName AND d.isLatest = false ORDER BY d.version DESC")
    List<DocumentMetadata> findHistoryByDocumentIdAndFieldName(@Param("documentId") String documentId, @Param("fieldName") String fieldName);

    @Query("SELECT d FROM DocumentMetadata d WHERE d.isLatest = true")
    Page<DocumentMetadata> findAllLatest(Pageable pageable);

    void deleteByDocumentId(String documentId);
}
