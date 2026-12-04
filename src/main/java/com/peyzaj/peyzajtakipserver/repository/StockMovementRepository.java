package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.StockMovementEntity;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovementEntity, Long> {

    // Silinmemiş (isDeleted = false) tek bir hareketi getirir
    @EntityGraph(attributePaths = "productType")
    Optional<StockMovementEntity> findByIdAndIsDeletedFalse(Long id);

    // Silinmemiş tüm hareketler, en yeni hareket en üstte.
    // @EntityGraph: productType aynı sorguda (JOIN) çekilir, her kayıt için ayrı sorgu (N+1) atılmaz.
    @EntityGraph(attributePaths = "productType")
    List<StockMovementEntity> findAllByIsDeletedFalseOrderByMovementDateDesc();

    // Belirli bir ürün tipine ait silinmemiş hareketler, en yeni hareket en üstte
    @EntityGraph(attributePaths = "productType")
    List<StockMovementEntity> findAllByProductType_IdAndIsDeletedFalseOrderByMovementDateDesc(Long productTypeId);

    // Belirli bir hareket tipine (IN, OUT, ...) göre silinmemiş hareketler
    @EntityGraph(attributePaths = "productType")
    List<StockMovementEntity> findAllByMovementTypeAndIsDeletedFalseOrderByMovementDateDesc(StockMovementType movementType);

    // Bir ürün tipinin mevcut stok miktarı: OUT hareketleri düşer, diğerleri (IN, RETURN, ADJUSTMENT) ekler.
    // Hiç hareket yoksa 0 döner.
    @Query("""
            SELECT COALESCE(SUM(CASE WHEN m.movementType = :outType THEN -m.quantity ELSE m.quantity END), 0)
            FROM StockMovementEntity m
            WHERE m.productType.id = :productTypeId
              AND m.isDeleted = false
            """)
    BigDecimal calculateCurrentStock(@Param("productTypeId") Long productTypeId,
                                     @Param("outType") StockMovementType outType);
}
