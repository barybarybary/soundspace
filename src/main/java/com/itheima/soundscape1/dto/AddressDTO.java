package com.itheima.soundscape1.dto;

import lombok.Data;

@Data
public class AddressDTO {
    private Long id;
    private String name;
    private String phone;
    private String province;
    private String city;
    private String district;
    private String detail;
    private Boolean isDefault;
    private String fullAddress;

    public String getFullAddress() {
        return province + city + district + detail;
    }
}