package com.peyzaj.peyzajtakipserver.util;

import org.modelmapper.ModelMapper;

import java.util.List;

public final class MapperUtil {

    private static final ModelMapper MODEL_MAPPER = new ModelMapper();

    private MapperUtil() {
    }

    // Tek bir nesneyi çevirir (Entity -> DTO ya da DTO -> Entity)
    public static <D> D map(Object source, Class<D> targetClass) {
        return MODEL_MAPPER.map(source, targetClass);
    }

    // Bir listeyi çevirir
    public static <S, D> List<D> mapList(List<S> sourceList, Class<D> targetClass) {
        return sourceList.stream()
                .map(item -> MODEL_MAPPER.map(item, targetClass))
                .toList();
    }
}
