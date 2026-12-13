package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.StockMovementEntity;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovementEntity, Long> {

    String SIGNED_QUANTITY =
            "case when m.movementType in :plusTypes then m.quantity " +
            "     when m.movementType = :minusType then -m.quantity " +
            "     else m.quantity end";

    // Silinmemiş (isDeleted = false) tek bir hareketi getirir
    @EntityGraph(attributePaths = "product")
    Optional<StockMovementEntity> findByIdAndIsDeletedFalse(Long id);

    // Silinmemiş tüm hareketler, en yeni hareket en üstte.
    // @EntityGraph: productType aynı sorguda (JOIN) çekilir, her kayıt için ayrı sorgu (N+1) atılmaz.
    @EntityGraph(attributePaths = "product")
    List<StockMovementEntity> findAllByIsDeletedFalseOrderByMovementDateDesc();

    // Belirli bir ürün tipine ait silinmemiş hareketler, en yeni hareket en üstte
    @EntityGraph(attributePaths = "product")
    List<StockMovementEntity> findAllByProduct_IdAndIsDeletedFalseOrderByMovementDateDesc(Long productTypeId);

    // Belirli bir hareket tipine (IN, OUT, ...) göre silinmemiş hareketler
    @EntityGraph(attributePaths = "product")
    List<StockMovementEntity> findAllByMovementTypeAndIsDeletedFalseOrderByMovementDateDesc(StockMovementType movementType);

    // Bir ürün tipinin mevcut stok miktarı: OUT hareketleri düşer, diğerleri (IN, RETURN, ADJUSTMENT) ekler.
    // Hiç hareket yoksa 0 döner.
    @Query("""
            SELECT COALESCE(SUM(CASE WHEN m.movementType = :outType THEN -m.quantity ELSE m.quantity END), 0)
            FROM StockMovementEntity m
            WHERE m.product.id = :productTypeId
              AND m.isDeleted = false
            """)
    BigDecimal calculateCurrentStock(@Param("productTypeId") Long productTypeId,
                                     @Param("outType") StockMovementType outType);

    @Query("select m.product.id as productTypeId, coalesce(sum(" + SIGNED_QUANTITY + "), 0) as quantity " +
            "from StockMovementEntity m where m.isDeleted = false and m.product.id in :ids " +
            "group by m.product.id")
    List<StockQuantityView> sumQuantitiesByProductTypeIds(@Param("ids") Collection<Long> productTypeIds,
                                                          @Param("plusTypes") Collection<StockMovementType> plusTypes,
                                                          @Param("minusType") StockMovementType minusType);

    @Query("select coalesce(sum(" + SIGNED_QUANTITY + "), 0) " +
            "from StockMovementEntity m where m.isDeleted = false and m.product.id = :id")
    BigDecimal sumQuantityByProductTypeId(@Param("id") Long productTypeId,
                                          @Param("plusTypes") Collection<StockMovementType> plusTypes,
                                          @Param("minusType") StockMovementType minusType);

    @Query("select m from StockMovementEntity m where m.isDeleted = false and m.product.id = :id " +
            "order by m.movementDate desc, m.id desc")
    List<StockMovementEntity> findByProductTypeId(@Param("id") Long productTypeId);

    interface StockQuantityView {
        Long getProductTypeId();
        BigDecimal getQuantity();
    }
}
