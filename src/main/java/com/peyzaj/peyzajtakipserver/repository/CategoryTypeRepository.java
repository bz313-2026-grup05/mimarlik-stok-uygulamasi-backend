package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryTypeRepository extends JpaRepository<ProductCategoryEntity, Long> {

    @Query("select c from ProductCategoryEntity c where c.isDeleted = false order by lower(c.name)")
    List<ProductCategoryEntity> findAllNotDeleted();

    @Query("select c from ProductCategoryEntity c where c.id = :id and c.isDeleted = false")
    Optional<ProductCategoryEntity> findNotDeletedById(@Param("id") Long id);

    @Query("select c from ProductCategoryEntity c where c.id in :ids")
    List<ProductCategoryEntity> findAllByIdIn(@Param("ids") List<Long> ids);
}
