package com.finora.recurring.dto;

import com.finora.recurring.RecurringTransaction;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RecurringMapper {
    RecurringResponse toResponse(RecurringTransaction recurringTransaction);
}
