package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.FormTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FormTemplateRepository extends JpaRepository<FormTemplate, Long> {

    Optional<FormTemplate> findByTemplateName(String templateName);

    boolean existsByTemplateName(String templateName);

    @Query("SELECT f FROM FormTemplate f WHERE f.contentType.id = :contentTypeId")
    List<FormTemplate> findByContentTypeId(@Param("contentTypeId") Long contentTypeId);

    @Query("SELECT f FROM FormTemplate f WHERE f.contentType.technicalName = :contentTypeName")
    List<FormTemplate> findByContentTypeTechnicalName(@Param("contentTypeName") String contentTypeName);

    @Query("SELECT f FROM FormTemplate f WHERE f.isDefault = true AND f.contentType.technicalName = :contentTypeName")
    Optional<FormTemplate> findDefaultByContentTypeTechnicalName(@Param("contentTypeName") String contentTypeName);

    List<FormTemplate> findByIsDefaultTrue();
}
