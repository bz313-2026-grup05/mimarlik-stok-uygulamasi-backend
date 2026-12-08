package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.StockMovementEntity;
import com.peyzaj.peyzajtakipserver.enums.StockMovementType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * product_types tablosunda miktar kolonu yoktur; güncel stok miktarı stock_movements üzerinden hesaplanır:
 * IN ve RETURN (+), OUT (-), ADJUSTMENT (işaretli fark olarak olduğu gibi eklenir).
 */
public interface StockMovementRepository extends JpaRepository<StockMovementEntity, Long> {

    String SIGNED_QUANTITY =
            "case when m.movementType in :plusTypes then m.quantity " +
            "     when m.movementType = :minusType then -m.quantity " +
            "     else m.quantity end";

    @Query("select m.productType.id as productTypeId, coalesce(sum(" + SIGNED_QUANTITY + "), 0) as quantity " +
            "from StockMovementEntity m where m.isDeleted = false and m.productType.id in :ids " +
            "group by m.productType.id")
    List<StockQuantityView> sumQuantitiesByProductTypeIds(@Param("ids") Collection<Long> productTypeIds,
                                                          @Param("plusTypes") Collection<StockMovementType> plusTypes,
                                                          @Param("minusType") StockMovementType minusType);

    @Query("select coalesce(sum(" + SIGNED_QUANTITY + "), 0) " +
            "from StockMovementEntity m where m.isDeleted = false and m.productType.id = :id")
    BigDecimal sumQuantityByProductTypeId(@Param("id") Long productTypeId,
                                          @Param("plusTypes") Collection<StockMovementType> plusTypes,
                                          @Param("minusType") StockMovementType minusType);

    @Query("select m from StockMovementEntity m where m.isDeleted = false and m.productType.id = :id " +
            "order by m.movementDate desc, m.id desc")
    List<StockMovementEntity> findByProductTypeId(@Param("id") Long productTypeId);

    interface StockQuantityView {
        Long getProductTypeId();
        BigDecimal getQuantity();
    }
}
