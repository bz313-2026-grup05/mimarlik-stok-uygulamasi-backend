package com.peyzaj.peyzajtakipserver.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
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