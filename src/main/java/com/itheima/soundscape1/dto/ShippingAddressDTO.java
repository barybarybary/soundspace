package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class ShippingAddressDTO {
    private Long id;
    private String name;
    private String phone;
    private String province;
    private String city;
    private String district;
    private String detail;
    private Boolean isDefault;
}