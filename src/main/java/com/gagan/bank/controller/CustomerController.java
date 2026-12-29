package com.gagan.bank.controller;

import com.gagan.bank.dto.AddressRequestDto;
import com.gagan.bank.dto.CustomerRequestDto;
import com.gagan.bank.dto.CustomerResponseDto;
import com.gagan.bank.dto.UpdateCustomerDto;
import com.gagan.bank.exception.InvalidRequestException;
import com.gagan.bank.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@AllArgsConstructor
@RequestMapping("/api/v1/customers")
@RestController
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping()
    public ResponseEntity<CustomerResponseDto> registerCustomer(@RequestBody @Valid CustomerRequestDto customerRequestDto) {
        CustomerResponseDto customerResponseDto = customerService.createCustomer(customerRequestDto);
        return new ResponseEntity<>(customerResponseDto, HttpStatus.CREATED);
    }

    @GetMapping("{id}")
    public ResponseEntity<CustomerResponseDto> getCustomer(@PathVariable Long id, Authentication authentication){
        CustomerResponseDto customerResponseDto = customerService.getCustomer(id,authentication);
        return new ResponseEntity<>(customerResponseDto, HttpStatus.OK);
    }

    @GetMapping("{id}/address")
    public ResponseEntity<AddressRequestDto> getAddress(@PathVariable Long id,Authentication authentication){
        AddressRequestDto response = customerService.getAddressOfCustomer(id,authentication);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping()
    public ResponseEntity<Page<CustomerResponseDto>> getAllCustomers(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 100, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction){

        if (!"id".equals(sort)) {
            throw new InvalidRequestException("Unsupported customer sort field. Only 'id' is allowed.");
        }

        if (!"asc".equalsIgnoreCase(direction) && !"desc".equalsIgnoreCase(direction)) {
            throw new InvalidRequestException("Invalid sort direction. Use 'asc' or 'desc'.");
        }

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc")?Sort.Direction.DESC:Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        return new ResponseEntity<>(customerService.getAllCustomers(pageable),HttpStatus.OK);
    }

    @PatchMapping("{id}")
    public ResponseEntity<CustomerResponseDto> updateCustomer(@PathVariable Long id,@RequestBody @Valid UpdateCustomerDto updateCustomerDto,Authentication authentication){
        CustomerResponseDto response = customerService.updateCustomer(id,updateCustomerDto,authentication);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PatchMapping("{id}/address")
    public ResponseEntity<CustomerResponseDto> updateCustomerAddress(@PathVariable Long id,@RequestBody @Valid AddressRequestDto addressRequestDto,Authentication authentication){
        CustomerResponseDto response = customerService.updateAddress(id,addressRequestDto,authentication);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
