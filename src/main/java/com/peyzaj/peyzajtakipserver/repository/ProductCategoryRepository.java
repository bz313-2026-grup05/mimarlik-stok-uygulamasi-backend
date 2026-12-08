package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductCategoryRepository extends JpaRepository<ProductCategoryEntity, Long> {

    // Silinmemiş (isDeleted = false) tek bir kategoriyi getirir
    Optional<ProductCategoryEntity> findByIdAndIsDeletedFalse(Long id);

    // Silinmemiş tüm kategoriler, isme göre sıralı
    List<ProductCategoryEntity> findAllByIsDeletedFalseOrderByNameAsc();

    // Silinmemiş ve aktif kategoriler (ürün eklerken seçilebilecekler), isme göre sıralı
    List<ProductCategoryEntity> findAllByIsActiveTrueAndIsDeletedFalseOrderByNameAsc();

    // Yeni kategori eklerken aynı isimde kategori var mı (büyük/küçük harf duyarsız)
    boolean existsByNameIgnoreCaseAndIsDeletedFalse(String name);

    // Güncellemede aynı isim başka bir kategoride var mı (kendisi hariç)
    boolean existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(String name, Long id);

    // Kategoriye bağlı silinmemiş ürün sayısı (ürünü olan kategori silinemez)
    @Query("""
            SELECT COUNT(p)
            FROM ProductEntity p
            WHERE p.category.id = :categoryId
              AND p.isDeleted = false
            """)
    long countActiveProductsByCategoryId(@Param("categoryId") Long categoryId);
}
