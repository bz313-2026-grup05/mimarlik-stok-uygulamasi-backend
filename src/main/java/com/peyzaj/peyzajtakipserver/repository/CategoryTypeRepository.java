package com.peyzaj.peyzajtakipserver.repository;

import com.peyzaj.peyzajtakipserver.entity.CategoryTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Not: CategoryTypeEntity'deki alan adı büyük harfle "Name" olarak tanımlı (kolon adı "name").
 * Entity'e dokunmamak için sorgular JPQL ile "c.Name" üzerinden yazılmıştır.
 */
public interface CategoryTypeRepository extends JpaRepository<CategoryTypeEntity, Long> {

    @Query("select c from CategoryTypeEntity c where c.isDeleted = false order by lower(c.Name)")
    List<CategoryTypeEntity> findAllNotDeleted();

    @Query("select c from CategoryTypeEntity c where c.id = :id and c.isDeleted = false")
    Optional<CategoryTypeEntity> findNotDeletedById(@Param("id") Long id);

    @Query("select c from CategoryTypeEntity c where c.id in :ids")
    List<CategoryTypeEntity> findAllByIdIn(@Param("ids") List<Long> ids);
}
