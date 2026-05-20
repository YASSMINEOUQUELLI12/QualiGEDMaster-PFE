package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.Category;
import com.qualiged.metadata.entity.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByParentCategoryIsNull();

    List<Category> findByParentCategoryId(Long parentId);

    @Query("SELECT c FROM Category c WHERE c.status = :status AND c.parentCategory IS NULL")
    List<Category> findRootByStatus(@Param("status") Status status);

    Page<Category> findByStatus(Status status, Pageable pageable);

    @Query("SELECT c FROM Category c WHERE c.name LIKE %:name%")
    List<Category> searchByName(@Param("name") String name);
}
