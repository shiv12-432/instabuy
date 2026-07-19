package com.instabuy.oms.mapper;

import com.instabuy.oms.dto.PaymentRequest;
import com.instabuy.oms.entity.Payment;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-07-19T13:13:04+0530",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.40.0.v20240919-1711, environment: Java 17.0.12 (Eclipse Adoptium)"
)
@Component
public class PaymentMapperImpl implements PaymentMapper {

    @Override
    public Payment toEntity(PaymentRequest request) {
        if ( request == null ) {
            return null;
        }

        Payment payment = new Payment();

        payment.setAmount( request.getAmount() );
        payment.setCustomerName( request.getCustomerName() );
        payment.setGateway( request.getGateway() );

        return payment;
    }
}
