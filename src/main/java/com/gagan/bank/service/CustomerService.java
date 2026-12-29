package com.gagan.bank.service;


import com.gagan.bank.dto.AddressRequestDto;
import com.gagan.bank.dto.CustomerRequestDto;
import com.gagan.bank.dto.CustomerResponseDto;
import com.gagan.bank.dto.UpdateCustomerDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;


public interface CustomerService {
    CustomerResponseDto createCustomer(CustomerRequestDto customerDto);
    CustomerResponseDto getCustomer(Long customerId, Authentication authentication);
    AddressRequestDto getAddressOfCustomer(Long id,Authentication authentication);
    Page<CustomerResponseDto> getAllCustomers(Pageable pageable);
    CustomerResponseDto updateCustomer(Long id,UpdateCustomerDto updateCustomerDto,Authentication authentication);
    CustomerResponseDto updateAddress(Long id, AddressRequestDto  addressDto, Authentication authentication);
}
