package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.ContentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContentTypeRepository extends JpaRepository<ContentType, Long> {

    List<ContentType> findByModel_Id(Long modelId);

    Optional<ContentType> findByTechnicalName(String technicalName);

    boolean existsByTechnicalName(String technicalName);

    Page<ContentType> findByIsActiveTrue(Pageable pageable);

    @Query("SELECT c FROM ContentType c WHERE c.model.id = :modelId AND c.isActive = true")
    List<ContentType> findByModelId(@Param("modelId") Long modelId);

    @Query("SELECT c FROM ContentType c WHERE c.model.technicalName = :modelName AND c.isActive = true")
    List<ContentType> findByModelTechnicalName(@Param("modelName") String modelName);

    @Query("SELECT c FROM ContentType c LEFT JOIN FETCH c.fields LEFT JOIN FETCH c.formSections WHERE c.id = :id")
    Optional<ContentType> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT c FROM ContentType c LEFT JOIN FETCH c.fields LEFT JOIN FETCH c.formSections WHERE c.technicalName = :name")
    Optional<ContentType> findByTechnicalNameWithFieldsAndSections(@Param("name") String name);
}
