package com.soundscape.dto;

import jakarta.validation.constraints.NotBlank;

public class AccountRequestDTO {
    @NotBlank(message = "账号不能为空")
    private String account;

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }
}