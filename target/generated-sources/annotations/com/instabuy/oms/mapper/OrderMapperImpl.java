package com.instabuy.oms.mapper;

import com.instabuy.oms.dto.OrderRequest;
import com.instabuy.oms.entity.OrderEntity;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-07-19T13:13:04+0530",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.40.0.v20240919-1711, environment: Java 17.0.12 (Eclipse Adoptium)"
)
@Component
public class OrderMapperImpl implements OrderMapper {

    @Override
    public OrderEntity toEntity(OrderRequest request) {
        if ( request == null ) {
            return null;
        }

        OrderEntity orderEntity = new OrderEntity();

        orderEntity.setCustomerName( request.getCustomerName() );
        orderEntity.setProductId( request.getProductId() );
        orderEntity.setQuantity( request.getQuantity() );

        return orderEntity;
    }
}
