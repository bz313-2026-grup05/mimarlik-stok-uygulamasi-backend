package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductTypeRepository extends JpaRepository<ProductEntity, Long> {

    // Stok hareketi oluşturulurken ürün tipinin var olduğunu kontrol etmek için
    Optional<ProductEntity> findByIdAndIsDeletedFalse(Long id);
}
