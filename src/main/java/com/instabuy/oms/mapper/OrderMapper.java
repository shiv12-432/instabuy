package com.instabuy.oms.mapper;

import com.instabuy.oms.dto.OrderRequest;
import com.instabuy.oms.entity.OrderEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** MapStruct mapper that converts an OrderRequest DTO to an OrderEntity, ignoring generated fields. */
@Mapper(componentModel = "spring")
public interface OrderMapper {

    /** Maps request fields to entity, leaving id, status, and createdAt to be set by the service layer. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    OrderEntity toEntity(OrderRequest request);
}
