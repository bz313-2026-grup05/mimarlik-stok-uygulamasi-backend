package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductTypeEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Stoklar = product_types tablosu. */
public interface ProductTypeRepository extends JpaRepository<ProductTypeEntity, Long> {

    @Query("select p from ProductTypeEntity p where p.id = :id and p.isDeleted = false")
    Optional<ProductTypeEntity> findNotDeletedById(@Param("id") Long id);

    /** Miktar değişikliklerinde eşzamanlı güncellemeleri sıralamak için satır kilidi (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductTypeEntity p where p.id = :id and p.isDeleted = false")
    Optional<ProductTypeEntity> findNotDeletedByIdForUpdate(@Param("id") Long id);

    @Query("select p from ProductTypeEntity p where p.isDeleted = false and lower(p.name) like :pattern order by lower(p.name)")
    List<ProductTypeEntity> searchByNamePattern(@Param("pattern") String lowerCasePattern);

    @Query("select p from ProductTypeEntity p where p.isDeleted = false and p.categoryId = :categoryId " +
            "and lower(p.name) like :pattern order by lower(p.name)")
    List<ProductTypeEntity> searchByCategoryAndNamePattern(@Param("categoryId") Long categoryId,
                                                           @Param("pattern") String lowerCasePattern);

    @Query("select count(p) from ProductTypeEntity p where p.isDeleted = false and p.categoryId = :categoryId")
    long countNotDeletedByCategoryId(@Param("categoryId") Long categoryId);

    @Query("select p.categoryId as categoryId, count(p) as stockCount from ProductTypeEntity p " +
            "where p.isDeleted = false group by p.categoryId")
    List<CategoryStockCountView> countNotDeletedGroupedByCategory();

    interface CategoryStockCountView {
        Long getCategoryId();
        Long getStockCount();
    }
}
