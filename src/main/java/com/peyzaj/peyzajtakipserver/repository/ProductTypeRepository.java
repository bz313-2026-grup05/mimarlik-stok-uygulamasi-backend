package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductTypeRepository extends JpaRepository<ProductTypeEntity, Long> {

    // Stok hareketi oluşturulurken ürün tipinin var olduğunu kontrol etmek için
    Optional<ProductTypeEntity> findByIdAndIsDeletedFalse(Long id);
}
