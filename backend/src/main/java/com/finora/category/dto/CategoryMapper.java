package com.finora.category.dto;

import com.finora.category.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
    @Mapping(target = "isDefault", source = "default")
    CategoryResponse toResponse(Category category);
}
