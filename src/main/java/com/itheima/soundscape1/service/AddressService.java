package com.itheima.soundscape1.service;

import com.itheima.soundscape1.dto.AddressDTO;
import com.itheima.soundscape1.entry.ShippingAddress;
import com.itheima.soundscape1.repository.ShippingAddressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AddressService {

    @Autowired
    private ShippingAddressRepository addressRepository;

    public List<AddressDTO> getUserAddresses(Long userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public AddressDTO getDefaultAddress(Long userId) {
        ShippingAddress address = addressRepository.findByUserIdAndIsDefaultTrue(userId);
        return address != null ? convertToDTO(address) : null;
    }

    @Transactional
    public AddressDTO addAddress(Long userId, AddressDTO addressDTO) {
        ShippingAddress address = new ShippingAddress();
        address.setUserId(userId);
        address.setName(addressDTO.getName());
        address.setPhone(addressDTO.getPhone());
        address.setProvince(addressDTO.getProvince());
        address.setCity(addressDTO.getCity());
        address.setDistrict(addressDTO.getDistrict());
        address.setDetail(addressDTO.getDetail());

        if (addressDTO.getIsDefault() != null && addressDTO.getIsDefault()) {
            addressRepository.clearDefaultAddress(userId);
            address.setIsDefault(true);
        } else {
            address.setIsDefault(false);
        }

        ShippingAddress savedAddress = addressRepository.save(address);
        return convertToDTO(savedAddress);
    }

    @Transactional
    public AddressDTO updateAddress(Long addressId, AddressDTO addressDTO) {
        ShippingAddress address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("地址不存在"));

        address.setName(addressDTO.getName());
        address.setPhone(addressDTO.getPhone());
        address.setProvince(addressDTO.getProvince());
        address.setCity(addressDTO.getCity());
        address.setDistrict(addressDTO.getDistrict());
        address.setDetail(addressDTO.getDetail());

        if (addressDTO.getIsDefault() != null && addressDTO.getIsDefault()) {
            addressRepository.clearDefaultAddress(address.getUserId());
            address.setIsDefault(true);
        }

        ShippingAddress updatedAddress = addressRepository.save(address);
        return convertToDTO(updatedAddress);
    }

    @Transactional
    public void deleteAddress(Long addressId) {
        addressRepository.deleteById(addressId);
    }

    @Transactional
    public AddressDTO setDefaultAddress(Long userId, Long addressId) {
        addressRepository.clearDefaultAddress(userId);

        ShippingAddress address = addressRepository.findById(addressId)
                .orElseThrow(() -> new RuntimeException("地址不存在"));
        address.setIsDefault(true);

        ShippingAddress updatedAddress = addressRepository.save(address);
        return convertToDTO(updatedAddress);
    }

    private AddressDTO convertToDTO(ShippingAddress address) {
        AddressDTO dto = new AddressDTO();
        dto.setId(address.getId());
        dto.setName(address.getName());
        dto.setPhone(address.getPhone());
        dto.setProvince(address.getProvince());
        dto.setCity(address.getCity());
        dto.setDistrict(address.getDistrict());
        dto.setDetail(address.getDetail());
        dto.setIsDefault(address.getIsDefault());
        return dto;
    }
}