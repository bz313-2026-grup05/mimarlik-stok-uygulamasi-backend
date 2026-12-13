package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductTypeRepository extends JpaRepository<ProductEntity, Long> {

    // Stok hareketi oluşturulurken ürün tipinin var olduğunu kontrol etmek için
    Optional<ProductEntity> findByIdAndIsDeletedFalse(Long id);

    @Query("select p from ProductEntity p where p.id = :id and p.isDeleted = false")
    Optional<ProductEntity> findNotDeletedById(@Param("id") Long id);

    /** Miktar değişikliklerinde eşzamanlı güncellemeleri sıralamak için satır kilidi (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductEntity p where p.id = :id and p.isDeleted = false")
    Optional<ProductEntity> findNotDeletedByIdForUpdate(@Param("id") Long id);

    @Query("select p from ProductEntity p where p.isDeleted = false and lower(p.name) like :pattern order by lower(p.name)")
    List<ProductEntity> searchByNamePattern(@Param("pattern") String lowerCasePattern);

    @Query("select p from ProductEntity p where p.isDeleted = false and p.category.id = :categoryId " +
            "and lower(p.name) like :pattern order by lower(p.name)")
    List<ProductEntity> searchByCategoryAndNamePattern(@Param("categoryId") Long categoryId,
                                                        @Param("pattern") String lowerCasePattern);

    @Query("select count(p) from ProductEntity p where p.isDeleted = false and p.category.id = :categoryId")
    long countNotDeletedByCategoryId(@Param("categoryId") Long categoryId);

    @Query("select p.category.id as categoryId, count(p) as stockCount from ProductEntity p " +
            "where p.isDeleted = false group by p.category.id")
    List<CategoryStockCountView> countNotDeletedGroupedByCategory();

    interface CategoryStockCountView {
        Long getCategoryId();
        Long getStockCount();
    }
}
