package com.instabuy.oms.dto;

import lombok.Data;

@Data
public class ShipmentPackageRequestDto {
    private String packageName;
    private Integer orderLimit;
}
