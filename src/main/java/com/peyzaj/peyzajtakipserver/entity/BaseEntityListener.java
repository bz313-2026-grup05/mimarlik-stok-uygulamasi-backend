package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import org.springframework.stereotype.Component;

@Component
public class BaseEntityListener {

    @PrePersist
    public void onPrePersist(BaseEntity baseEntity){
        //implamantasyon kısmı sonra oluşturulacak
    }

    @PreUpdate
    public void onPreUpdate(BaseEntity baseEntity){
        //implamantasyon kısmı sonra oluşturulacak
    }
}