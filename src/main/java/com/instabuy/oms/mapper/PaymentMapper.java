package com.instabuy.oms.mapper;

import com.instabuy.oms.dto.PaymentRequest;
import com.instabuy.oms.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** MapStruct mapper that converts a PaymentRequest DTO to a Payment entity, ignoring generated fields. */
@Mapper(componentModel = "spring")
public interface PaymentMapper {

    /** Maps request fields to entity, leaving id, status, and createdAt to be set by the service layer. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Payment toEntity(PaymentRequest request);
}
