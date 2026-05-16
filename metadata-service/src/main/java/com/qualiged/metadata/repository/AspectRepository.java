package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.Aspect;
import com.qualiged.metadata.entity.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AspectRepository extends JpaRepository<Aspect, Long> {

    List<Aspect> findByModel_Id(Long modelId);

    Optional<Aspect> findByTechnicalName(String technicalName);

    boolean existsByTechnicalName(String technicalName);

    Page<Aspect> findByStatus(Status status, Pageable pageable);

    Page<Aspect> findByIsActiveTrue(Pageable pageable);

    @Query("SELECT a FROM Aspect a WHERE a.model.id = :modelId AND a.isActive = true")
    List<Aspect> findByModelId(@Param("modelId") Long modelId);

    @Query("SELECT a FROM Aspect a WHERE a.model.technicalName = :modelName AND a.isActive = true")
    List<Aspect> findByModelTechnicalName(@Param("modelName") String modelName);

    @Query("SELECT a FROM Aspect a LEFT JOIN FETCH a.aspectFields WHERE a.id = :id")
    Optional<Aspect> findByIdWithFields(@Param("id") Long id);

    @Query("SELECT a FROM Aspect a JOIN a.contentTypeAspects ca WHERE ca.contentType.id = :contentTypeId")
    List<Aspect> findByContentTypeId(@Param("contentTypeId") Long contentTypeId);
}
