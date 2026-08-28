package com.soundscape.dto;

import lombok.Data;

@Data
public class ShipRequest {
    private String shippingCompany;
    private String trackingNumber;
}