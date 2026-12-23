package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.NotificationDto;
import com.peyzaj.peyzajtakipserver.entity.NotificationEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NotificationConverter {

    public NotificationDto toDto(NotificationEntity entity) {
        if (entity == null) return null;
        return NotificationDto.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .title(entity.getTitle())
                .message(entity.getMessage())
                .type(entity.getType())
                .isRead(entity.getIsRead())
                .readDateTime(entity.getReadDateTime())
                .productId(entity.getProductId())
                .projectId(entity.getProjectId())
                .insertDateTime(entity.getInsertDateTime())
                .build();
    }

    public List<NotificationDto> toDtoList(List<NotificationEntity> entities) {
        return entities.stream().map(this::toDto).toList();
    }

    public NotificationEntity toEntity(NotificationDto dto) {
        NotificationEntity entity = new NotificationEntity();
        updateEntity(entity, dto);
        return entity;
    }

    public void updateEntity(NotificationEntity entity, NotificationDto dto) {
        entity.setUserId(dto.getUserId());
        entity.setTitle(dto.getTitle());
        entity.setMessage(dto.getMessage());
        entity.setType(dto.getType());
        entity.setIsRead(dto.getIsRead() == null ? Boolean.FALSE : dto.getIsRead());
        entity.setReadDateTime(dto.getReadDateTime());
        entity.setProductId(dto.getProductId());
        entity.setProjectId(dto.getProjectId());
    }
}
