package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    @EntityGraph(attributePaths = "category")
    Optional<ProductEntity> findByIdAndIsDeletedFalse(Long id);

    @EntityGraph(attributePaths = "category")
    List<ProductEntity> findAllByIsDeletedFalseOrderByNameAsc();

    @EntityGraph(attributePaths = "category")
    List<ProductEntity> findAllByCategory_IdAndIsDeletedFalseOrderByNameAsc(Long categoryId);
}
