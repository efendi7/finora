package com.finora.budget.dto;

import com.finora.budget.Budget;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BudgetMapper {
    BudgetResponse toResponse(Budget budget);
}
