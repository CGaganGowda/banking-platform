package com.gagan.bank.service;

import com.gagan.bank.dto.*;
import com.gagan.bank.enums.Role;
import com.gagan.bank.exception.AddressNotFoundException;
import com.gagan.bank.exception.AlreadyExistsException;
import com.gagan.bank.exception.CustomerNotFoundException;
import com.gagan.bank.model.Address;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.security.AuthenticationUtils;
import com.gagan.bank.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@AllArgsConstructor
@Service
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;


    @Transactional
    @Override
    public CustomerResponseDto createCustomer(CustomerRequestDto customerDto) {

        validateCustomer(customerDto);

        User user = modelMapper.map(customerDto, User.class);
        user.setRole(Role.ROLE_CUSTOMER);
        user.setPassword(passwordEncoder.encode(customerDto.getPassword()));

        User savedUser = userRepository.save(user);

        Customer customer = modelMapper.map(customerDto, Customer.class);

        if (customerDto.getAddressRequestDto() != null) {
            customer.setAddress(
                    modelMapper.map(customerDto.getAddressRequestDto(), Address.class)
            );
        }

        customer.setUser(savedUser);
        Customer savedCustomer = customerRepository.save(customer);

        return mapToCustomerResponseDto(savedCustomer);
    }

    private void validateCustomer(CustomerRequestDto customerDto) {

        if (userRepository.existsByUsername(customerDto.getUsername())) {
            throw new AlreadyExistsException("Username already exists");
        }

        if (customerRepository.existsByEmail(customerDto.getEmail())) {
            throw new AlreadyExistsException("Email already exists");
        }

        if (customerRepository.existsByPhone(customerDto.getPhone())) {
            throw new AlreadyExistsException("Phone already exists");
        }
    }

    @Transactional(readOnly = true)
    @Override
    public CustomerResponseDto getCustomer(Long customerId, Authentication authentication) {
        Customer customer = customerRepository.findById(customerId).orElseThrow(
                () -> new CustomerNotFoundException("Customer with id: " + customerId+ " not found")
        );

        String authenticatedUsername = authentication.getName();
        String customerOwnerUsername = customer.getUser().getUsername();

        if (!authenticatedUsername.equals(customerOwnerUsername) && !AuthenticationUtils.isAdmin(authentication)) {
            throw new AccessDeniedException("You are not authorized to access this customer");
        }

        return mapToCustomerResponseDto(customer);
    }

    @Transactional(readOnly = true)
    @Override
    public AddressRequestDto getAddressOfCustomer(Long id,Authentication authentication) {
        Customer customer = customerRepository.findById(id).orElseThrow(
                () -> new CustomerNotFoundException("Customer with id: " + id + " not found")
        );

        String authenticatedUsername = authentication.getName();
        String customerOwnerUsername = customer.getUser().getUsername();

        if (!authenticatedUsername.equals(customerOwnerUsername) && !AuthenticationUtils.isAdmin(authentication)) {
            throw new AccessDeniedException("You are not authorized to access this customer's address");
        }

        Address address = customer.getAddress();
        if(address == null) {
            throw new AddressNotFoundException("Address with id: " + id + " not found");
        }
        return modelMapper.map(address, AddressRequestDto.class);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<CustomerResponseDto> getAllCustomers(Pageable pageable) {
        return customerRepository.findAll(pageable)
                .map(this::mapToCustomerResponseDto);
    }

    @Transactional
    @Override
    public CustomerResponseDto updateCustomer(Long id,UpdateCustomerDto updateCustomerDto, Authentication authentication) {
        Customer customer = customerRepository.findById(id).orElseThrow(
                () -> new CustomerNotFoundException("Customer with id: " + id + " not found")
        );

        String authenticatedUsername = authentication.getName();

        String customerOwnerUsername = customer.getUser()
                .getUsername();

        if (!authenticatedUsername.equals(customerOwnerUsername)) {
            throw new AccessDeniedException("You are not authorized to update this customer");
        }

        if(updateCustomerDto.getFirstName() != null) {
            customer.setFirstName(updateCustomerDto.getFirstName().trim());
        }
        if(updateCustomerDto.getLastName() != null) {
            customer.setLastName(updateCustomerDto.getLastName().trim());
        }
        return mapToCustomerResponseDto(customer);
    }

    @Transactional
    @Override
    public CustomerResponseDto updateAddress(Long id, AddressRequestDto addressDto,Authentication authentication) {
        Customer customer = customerRepository.findById(id).orElseThrow(
                () ->  new CustomerNotFoundException("Customer with id: " + id + " not found")
        );

        String authenticatedUsername = authentication.getName();

        String customerOwnerUsername = customer.getUser().getUsername();

        if (!authenticatedUsername.equals(customerOwnerUsername)) {
            throw new AccessDeniedException("You are not authorized to update this customer address");
        }

        Address address = customer.getAddress();
        if(address == null){
            throw new AddressNotFoundException("Address with id: " + id + " not found");
        }

        if(addressDto.getAddress1() != null) {
            address.setAddress1(addressDto.getAddress1().trim());
        }
        if(addressDto.getAddress2() != null) {
            address.setAddress2(addressDto.getAddress2().trim());
        }
        if(addressDto.getCity() != null) {
            address.setCity(addressDto.getCity().trim());
        }
        if(addressDto.getState() != null) {
            address.setState(addressDto.getState().trim());
        }
        if(addressDto.getCountry() != null) {
            address.setCountry(addressDto.getCountry().trim());
        }
        if(addressDto.getZipcode() != null) {
            address.setZipcode(addressDto.getZipcode().trim());
        }

        return mapToCustomerResponseDto(customer);
    }


    public CustomerResponseDto mapToCustomerResponseDto(Customer customer){
        CustomerResponseDto response = modelMapper.map(customer, CustomerResponseDto.class);
        response.setUsername(customer.getUser().getUsername());
        response.setUserId(customer.getUser().getUserId());
        if(customer.getAddress() != null){
            response.setAddressResponseDto(modelMapper.map(customer.getAddress(), AddressResponseDto.class));
        }
        return response;
    }
}
