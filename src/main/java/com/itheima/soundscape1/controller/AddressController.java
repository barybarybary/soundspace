package com.itheima.soundscape1.controller;

import com.itheima.soundscape1.dto.AddressDTO;
import com.itheima.soundscape1.service.AddressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/addresses")
@CrossOrigin
public class AddressController {

    @Autowired
    private AddressService addressService;

    // ==================== 查询接口 ====================
    // 通过路径参数获取用户地址（原有）
    @GetMapping("/user/{userId}")
    public List<AddressDTO> getUserAddresses(@PathVariable Long userId) {
        return addressService.getUserAddresses(userId);
    }

    // 通过查询参数获取用户地址（兼容前端 /addresses?userId=xxx）
    @GetMapping
    public List<AddressDTO> getAddresses(@RequestParam Long userId) {
        return addressService.getUserAddresses(userId);
    }

    // 获取默认地址
    @GetMapping("/user/{userId}/default")
    public AddressDTO getDefaultAddress(@PathVariable Long userId) {
        return addressService.getDefaultAddress(userId);
    }

    // ==================== 新增接口 ====================
    // 通过路径参数添加地址（原有）
    @PostMapping("/user/{userId}")
    public AddressDTO addAddressByPath(
            @PathVariable Long userId,
            @RequestBody AddressDTO addressDTO) {
        return addressService.addAddress(userId, addressDTO);
    }

    // 通过查询参数添加地址（兼容前端 POST /addresses?userId=xxx）
    @PostMapping
    public AddressDTO addAddressByQuery(
            @RequestParam Long userId,
            @RequestBody AddressDTO addressDTO) {
        return addressService.addAddress(userId, addressDTO);
    }

    // ==================== 修改/删除接口 ====================
    // 更新地址（路径参数 id）
    @PutMapping("/{id}")
    public AddressDTO updateAddress(
            @PathVariable Long id,
            @RequestBody AddressDTO addressDTO) {
        return addressService.updateAddress(id, addressDTO);
    }

    // 删除地址
    @DeleteMapping("/{id}")
    public void deleteAddress(@PathVariable Long id) {
        addressService.deleteAddress(id);
    }

    // 设置默认地址（注意前端调用路径为 /addresses/{id}/default，需匹配）
    @PutMapping("/{addressId}/default")
    public AddressDTO setDefaultAddress(
            @RequestParam Long userId,   // 需要从查询参数获取 userId
            @PathVariable Long addressId) {
        return addressService.setDefaultAddress(userId, addressId);
    }

    // 原有的路径参数设置默认地址（可选保留）
    @PutMapping("/user/{userId}/default/{addressId}")
    public AddressDTO setDefaultAddressByPath(
            @PathVariable Long userId,
            @PathVariable Long addressId) {
        return addressService.setDefaultAddress(userId, addressId);
    }
}