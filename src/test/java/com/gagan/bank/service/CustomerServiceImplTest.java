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
import com.gagan.bank.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ModelMapper modelMapper;
    @InjectMocks
    private CustomerServiceImpl customerService;
    @Mock
    private Authentication authentication;

    @Test
    void shouldGetCustomerSuccessfully() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);
        when(authentication.getName()).thenReturn("test");
        CustomerResponseDto result = customerService.getCustomer(customerId,authentication);

        assertSame(responseDto, result);

        verify(customerRepository).findById(customerId);
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }
    @Test
    void shouldThrowCustomerNotFoundExceptionWhenCustomerDoesNotExist(){
        Long customerId = 1L;

        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

        CustomerNotFoundException exception = assertThrows(CustomerNotFoundException.class,() -> customerService.getCustomer(customerId,authentication));

        assertEquals("Customer with id: " + customerId+ " not found", exception.getMessage());
        verify(customerRepository).findById(customerId);
        verifyNoInteractions(modelMapper);
    }

    @Test
    void shouldDenyAccessWhenCustomerBelongsToAnotherUser() {
        Long customerId = 1L;

        User user = new User();
        user.setUsername("otherUser");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);

        when(authentication.getName()).thenReturn("test");
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        assertThrows(AccessDeniedException.class, () -> customerService.getCustomer(customerId, authentication));

        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verifyNoInteractions(modelMapper);
    }

    @Test
    void shouldGetAddressOfCustomerSuccessfully(){
        Long customerId = 1L;
        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Address address = new Address();

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(address);

        AddressRequestDto addressRequestDto = new AddressRequestDto();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(modelMapper.map(address, AddressRequestDto.class)).thenReturn(addressRequestDto);
        when(authentication.getName()).thenReturn("test");
        AddressRequestDto requestDto = customerService.getAddressOfCustomer(customerId,authentication);

        assertSame(addressRequestDto, requestDto);
        verify(customerRepository).findById(customerId);
        verify(modelMapper).map(address, AddressRequestDto.class);
    }
    @Test
    void shouldThrowCustomerNotFoundExceptionWhenGettingAddressForNonExistingCustomer(){
        Long customerId = 1L;

        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());
        CustomerNotFoundException exception = assertThrows(CustomerNotFoundException.class, () -> customerService.getAddressOfCustomer(customerId,authentication));

        assertEquals("Customer with id: " + customerId+ " not found", exception.getMessage());
        verify(customerRepository).findById(customerId);
        verifyNoInteractions(modelMapper);
    }
    @Test
    void shouldThrowAddressNotFoundExceptionWhenCustomerHasNoAddress(){
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(null);

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(authentication.getName()).thenReturn("test");
        AddressNotFoundException exception = assertThrows(AddressNotFoundException.class, ()-> customerService.getAddressOfCustomer(customerId,authentication));

        assertTrue(exception.getMessage().contains("Address with id: " + customerId + " not found"));
        verify(customerRepository).findById(customerId);
        verifyNoInteractions(modelMapper);
    }
    @Test
    void shouldDenyAccessWhenAddressBelongsToAnotherUser() {
        Long customerId = 1L;

        User user = new User();
        user.setUsername("otherUser");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);

        when(authentication.getName()).thenReturn("test");
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        assertThrows(AccessDeniedException.class, () -> customerService.getAddressOfCustomer(customerId, authentication));

        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verifyNoInteractions(modelMapper);
    }

    @Test
    void shouldGetAllCustomersSuccessfully() {
        Pageable pageable = PageRequest.of(0, 10);

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setUser(user);

        Page<Customer> customerPage = new PageImpl<>(List.of(customer), pageable, 1);

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(customerRepository.findAll(pageable)).thenReturn(customerPage);

        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        Page<CustomerResponseDto> result = customerService.getAllCustomers(pageable);

        assertEquals(1, result.getTotalElements());
        assertSame(responseDto, result.getContent().getFirst());

        verify(customerRepository).findAll(pageable);
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }
    @Test
    void shouldReturnEmptyPageWhenNoCustomersExist() {
        Pageable pageable = PageRequest.of(0, 10);

        Page<Customer> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(customerRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<CustomerResponseDto> result = customerService.getAllCustomers(pageable);

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());
        verify(customerRepository).findAll(pageable);
        verifyNoInteractions(modelMapper);
    }
    @Test
    void shouldUpdateCustomerSuccessfully() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setFirstName("OldFirst");
        customer.setLastName("OldLast");
        customer.setUser(user);

        UpdateCustomerDto updateDto = new UpdateCustomerDto();
        updateDto.setFirstName("  NewFirst  ");
        updateDto.setLastName("  NewLast  ");

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(authentication.getName()).thenReturn("test");
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        CustomerResponseDto result = customerService.updateCustomer(customerId, updateDto,authentication);

        assertSame(responseDto, result);
        assertEquals("NewFirst", customer.getFirstName());
        assertEquals("NewLast", customer.getLastName());
        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }

    @Test
    void shouldThrowAccessDeniedExceptionWhenUpdatingCustomerOwnedByAnotherUser() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setFirstName("OldFirst");
        customer.setLastName("OldLast");
        customer.setUser(user);

        UpdateCustomerDto updateDto = new UpdateCustomerDto();
        updateDto.setFirstName("NewFirst");
        updateDto.setLastName("NewLast");

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        when(authentication.getName()).thenReturn("otherUser");

        assertThrows(AccessDeniedException.class, () -> customerService.updateCustomer(customerId, updateDto, authentication));

        assertEquals("OldFirst", customer.getFirstName());
        assertEquals("OldLast", customer.getLastName());

        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verifyNoInteractions(modelMapper);
    }

    @Test
    void shouldThrowCustomerNotFoundExceptionWhenUpdatingNonExistingCustomer() {
        Long customerId = 1L;

        UpdateCustomerDto updateDto = new UpdateCustomerDto();
        updateDto.setFirstName("NewFirst");
        updateDto.setLastName("NewLast");

        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> customerService.updateCustomer(customerId, updateDto,authentication));

        verify(customerRepository).findById(customerId);
        verifyNoInteractions(modelMapper);
    }
    @Test
    void shouldUpdateOnlyProvidedCustomerFields() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setFirstName("OldFirst");
        customer.setLastName("ExistingLast");
        customer.setUser(user);

        UpdateCustomerDto updateDto = new UpdateCustomerDto();
        updateDto.setFirstName("  NewFirst  ");
        updateDto.setLastName(null);

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(authentication.getName()).thenReturn("test");
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        CustomerResponseDto result = customerService.updateCustomer(customerId, updateDto,authentication);

        assertSame(responseDto, result);
        assertEquals("NewFirst", customer.getFirstName());
        assertEquals("ExistingLast", customer.getLastName());

        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }
    @Test
    void shouldUpdateAddressSuccessfully() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Address address = new Address();
        address.setAddress1("Old Address 1");
        address.setAddress2("Old Address 2");
        address.setCity("Old City");
        address.setState("Old State");
        address.setCountry("Old Country");
        address.setZipcode("111111");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(address);

        AddressRequestDto addressDto = new AddressRequestDto();
        addressDto.setAddress1("  New Address 1  ");
        addressDto.setAddress2("  New Address 2  ");
        addressDto.setCity("  New City  ");
        addressDto.setState("  New State  ");
        addressDto.setCountry("  New Country  ");
        addressDto.setZipcode("  222222  ");

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);
        when(authentication.getName()).thenReturn("test");

        CustomerResponseDto result = customerService.updateAddress(customerId, addressDto,authentication);

        assertSame(responseDto, result);

        assertEquals("New Address 1", address.getAddress1());
        assertEquals("New Address 2", address.getAddress2());
        assertEquals("New City", address.getCity());
        assertEquals("New State", address.getState());
        assertEquals("New Country", address.getCountry());
        assertEquals("222222", address.getZipcode());

        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }
    @Test
    void shouldThrowCustomerNotFoundExceptionWhenUpdatingAddressForNonExistingCustomer() {
        Long customerId = 1L;

        AddressRequestDto addressDto = new AddressRequestDto();
        addressDto.setCity("Bengaluru");

        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> customerService.updateAddress(customerId, addressDto,authentication));

        verify(customerRepository).findById(customerId);
        verifyNoInteractions(modelMapper);
    }
    @Test
    void shouldThrowAddressNotFoundExceptionWhenUpdatingAddressForCustomerWithoutAddress() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(null);

        AddressRequestDto addressDto = new AddressRequestDto();
        addressDto.setCity("Bengaluru");

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(authentication.getName()).thenReturn("test");

        assertThrows(AddressNotFoundException.class, () -> customerService.updateAddress(customerId, addressDto,authentication));

        verify(customerRepository).findById(customerId);
        verifyNoInteractions(modelMapper);
    }
    @Test
    void shouldUpdateOnlyProvidedAddressFields() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Address address = new Address();
        address.setAddress1("Existing Address");
        address.setAddress2("Existing Address 2");
        address.setCity("Old City");
        address.setState("Existing State");
        address.setCountry("Existing Country");
        address.setZipcode("111111");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(address);

        AddressRequestDto addressDto = new AddressRequestDto();
        addressDto.setCity("  New City  ");

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);
        when(authentication.getName()).thenReturn("test");

        CustomerResponseDto result = customerService.updateAddress(customerId, addressDto,authentication);

        assertSame(responseDto, result);
        assertEquals("Existing Address", address.getAddress1());
        assertEquals("Existing Address 2", address.getAddress2());
        assertEquals("New City", address.getCity());
        assertEquals("Existing State", address.getState());
        assertEquals("Existing Country", address.getCountry());
        assertEquals("111111", address.getZipcode());

        verify(customerRepository).findById(customerId);
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }

    @Test
    void shouldThrowAccessDeniedExceptionWhenUpdatingAddressOfAnotherCustomer() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test_access");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);

        Address address = new Address();
        address.setAddress1("Old Address");
        address.setCity("Bengaluru");
        customer.setAddress(address);

        AddressRequestDto addressDto = new AddressRequestDto();
        addressDto.setAddress1("New Address");

        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        when(authentication.getName()).thenReturn("otherUser");

        assertThrows(AccessDeniedException.class, () -> customerService.updateAddress(customerId, addressDto, authentication));

        assertEquals("Old Address", address.getAddress1());

        verify(customerRepository).findById(customerId);
        verify(authentication).getName();
        verifyNoInteractions(modelMapper);
    }

    @Test
    void shouldThrowAlreadyExistsExceptionWhenUsernameAlreadyExists() {
        CustomerRequestDto customerDto = new CustomerRequestDto();
        customerDto.setUsername("existing");
        customerDto.setEmail("test@example.com");
        customerDto.setPhone("9876543210");

        when(userRepository.existsByUsername(customerDto.getUsername()))
                .thenReturn(true);

        assertThrows(AlreadyExistsException.class, () -> customerService.createCustomer(customerDto));

        verify(userRepository).existsByUsername(customerDto.getUsername());
        verifyNoInteractions(customerRepository, modelMapper, passwordEncoder);
    }
    @Test
    void shouldThrowAlreadyExistsExceptionWhenEmailAlreadyExists() {
        CustomerRequestDto customerDto = new CustomerRequestDto();
        customerDto.setUsername("new_user");
        customerDto.setEmail("existing@example.com");
        customerDto.setPhone("9876543210");

        when(userRepository.existsByUsername(customerDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(customerDto.getEmail())).thenReturn(true);

        assertThrows(AlreadyExistsException.class, () -> customerService.createCustomer(customerDto));
        verify(userRepository).existsByUsername(customerDto.getUsername());
        verify(customerRepository).existsByEmail(customerDto.getEmail());
        verifyNoInteractions(modelMapper, passwordEncoder);
        verify(userRepository, never()).save(any(User.class));
        verify(customerRepository, never()).save(any(Customer.class));
    }
    @Test
    void shouldThrowAlreadyExistsExceptionWhenPhoneAlreadyExists() {
        CustomerRequestDto customerDto = new CustomerRequestDto();
        customerDto.setUsername("new_user");
        customerDto.setEmail("new@example.com");
        customerDto.setPhone("9876543210");

        when(userRepository.existsByUsername(customerDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(customerDto.getEmail())).thenReturn(false);
        when(customerRepository.existsByPhone(customerDto.getPhone())).thenReturn(true);

        assertThrows(AlreadyExistsException.class, () -> customerService.createCustomer(customerDto));
        verify(userRepository).existsByUsername(customerDto.getUsername());
        verify(customerRepository).existsByEmail(customerDto.getEmail());
        verify(customerRepository).existsByPhone(customerDto.getPhone());
        verifyNoInteractions(modelMapper, passwordEncoder);
        verify(userRepository, never()).save(any(User.class));
        verify(customerRepository, never()).save(any(Customer.class));
    }
    @Test
    void shouldCreateCustomerSuccessfullyWithoutAddress() {
        CustomerRequestDto customerDto = new CustomerRequestDto();
        customerDto.setUsername("new_user");
        customerDto.setEmail("new@example.com");
        customerDto.setPhone("9876543210");
        customerDto.setPassword("rawPassword");
        customerDto.setAddressRequestDto(null);

        User user = new User();
        user.setUsername("new_user");

        User savedUser = new User();
        savedUser.setUserId(10L);
        savedUser.setUsername("new_user");

        Customer customer = new Customer();
        customer.setId(1L);
        customer.setUser(savedUser);

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(userRepository.existsByUsername(customerDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(customerDto.getEmail())).thenReturn(false);
        when(customerRepository.existsByPhone(customerDto.getPhone())).thenReturn(false);
        when(modelMapper.map(customerDto, User.class)).thenReturn(user);
        when(passwordEncoder.encode(customerDto.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(user)).thenReturn(savedUser);
        when(modelMapper.map(customerDto, Customer.class)).thenReturn(customer);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        CustomerResponseDto result = customerService.createCustomer(customerDto);

        assertSame(responseDto, result);
        assertEquals(Role.ROLE_CUSTOMER, user.getRole());
        assertEquals("encodedPassword", user.getPassword());
        assertSame(savedUser, customer.getUser());
        verify(userRepository).existsByUsername(customerDto.getUsername());
        verify(customerRepository).existsByEmail(customerDto.getEmail());
        verify(customerRepository).existsByPhone(customerDto.getPhone());
        verify(modelMapper).map(customerDto, User.class);
        verify(passwordEncoder).encode(customerDto.getPassword());
        verify(userRepository).save(user);
        verify(modelMapper).map(customerDto, Customer.class);
        verify(customerRepository).save(customer);
        verify(modelMapper).map(customer, CustomerResponseDto.class);
        verify(modelMapper, never()).map(any(AddressRequestDto.class), eq(Address.class));
    }
    @Test
    void shouldCreateCustomerSuccessfullyWithAddress() {
        CustomerRequestDto customerDto = new CustomerRequestDto();
        customerDto.setUsername("new_user");
        customerDto.setEmail("new@example.com");
        customerDto.setPhone("9876543210");
        customerDto.setPassword("rawPassword");

        AddressRequestDto addressDto = new AddressRequestDto();
        addressDto.setAddress1("123 Main Street");
        addressDto.setCity("Bengaluru");

        customerDto.setAddressRequestDto(addressDto);

        User user = new User();
        User savedUser = new User();
        savedUser.setUserId(10L);
        savedUser.setUsername("new_user");

        Address address = new Address();
        address.setAddress1("123 Main Street");
        address.setCity("Bengaluru");

        Customer customer = new Customer();
        customer.setId(1L);

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(userRepository.existsByUsername(customerDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(customerDto.getEmail())).thenReturn(false);
        when(customerRepository.existsByPhone(customerDto.getPhone())).thenReturn(false);
        when(modelMapper.map(customerDto, User.class)).thenReturn(user);
        when(passwordEncoder.encode(customerDto.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(user)).thenReturn(savedUser);
        when(modelMapper.map(customerDto, Customer.class)).thenReturn(customer);
        when(modelMapper.map(addressDto, Address.class)).thenReturn(address);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        CustomerResponseDto result = customerService.createCustomer(customerDto);

        assertSame(responseDto, result);
        assertEquals(Role.ROLE_CUSTOMER, user.getRole());
        assertEquals("encodedPassword", user.getPassword());
        assertSame(savedUser, customer.getUser());
        assertSame(address, customer.getAddress());
        verify(userRepository).existsByUsername(customerDto.getUsername());
        verify(customerRepository).existsByEmail(customerDto.getEmail());
        verify(customerRepository).existsByPhone(customerDto.getPhone());
        verify(modelMapper).map(customerDto, User.class);
        verify(passwordEncoder).encode(customerDto.getPassword());
        verify(userRepository).save(user);
        verify(modelMapper).map(customerDto, Customer.class);
        verify(modelMapper).map(addressDto, Address.class);
        verify(customerRepository).save(customer);
        verify(modelMapper).map(customer, CustomerResponseDto.class);
    }
    @Test
    void shouldMapCustomerToResponseSuccessfullyWithAddress() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Address address = new Address();

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(address);

        CustomerResponseDto responseDto = new CustomerResponseDto();
        AddressResponseDto addressResponseDto = new AddressResponseDto();

        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);
        when(modelMapper.map(address, AddressResponseDto.class)).thenReturn(addressResponseDto);

        CustomerResponseDto result = customerService.mapToCustomerResponseDto(customer);

        assertSame(responseDto, result);
        assertEquals("test", result.getUsername());
        assertEquals(10L, result.getUserId());
        assertSame(addressResponseDto, result.getAddressResponseDto());
        verify(modelMapper).map(customer, CustomerResponseDto.class);
        verify(modelMapper).map(address, AddressResponseDto.class);
    }
    @Test
    void shouldMapCustomerToResponseSuccessfullyWithoutAddress() {
        Long customerId = 1L;

        User user = new User();
        user.setUserId(10L);
        user.setUsername("test");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setUser(user);
        customer.setAddress(null);

        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        CustomerResponseDto result = customerService.mapToCustomerResponseDto(customer);

        assertSame(responseDto, result);
        assertEquals("test", result.getUsername());
        assertEquals(10L, result.getUserId());
        assertNull(result.getAddressResponseDto());
        verify(modelMapper).map(customer, CustomerResponseDto.class);
        verify(modelMapper, never()).map(any(Address.class), eq(AddressResponseDto.class));
    }
    @Test
    void shouldSetCustomerRoleAndEncodedPasswordBeforeSavingUser() {
        CustomerRequestDto customerDto = new CustomerRequestDto();
        customerDto.setUsername("new");
        customerDto.setEmail("new@example.com");
        customerDto.setPhone("9876543210");
        customerDto.setPassword("rawPassword");

        User user = new User();
        User savedUser = new User();
        savedUser.setUserId(10L);
        savedUser.setUsername("new");

        Customer customer = new Customer();
        CustomerResponseDto responseDto = new CustomerResponseDto();

        when(userRepository.existsByUsername(customerDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(customerDto.getEmail())).thenReturn(false);
        when(customerRepository.existsByPhone(customerDto.getPhone())).thenReturn(false);
        when(modelMapper.map(customerDto, User.class)).thenReturn(user);
        when(passwordEncoder.encode(customerDto.getPassword())).thenReturn("encodedPassword");
        when(userRepository.save(user)).thenReturn(savedUser);
        when(modelMapper.map(customerDto, Customer.class)).thenReturn(customer);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(modelMapper.map(customer, CustomerResponseDto.class)).thenReturn(responseDto);

        customerService.createCustomer(customerDto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUserArgument = userCaptor.getValue();

        assertEquals(Role.ROLE_CUSTOMER, savedUserArgument.getRole());
        assertEquals("encodedPassword", savedUserArgument.getPassword());
        assertNotEquals("rawPassword", savedUserArgument.getPassword());
        verify(passwordEncoder).encode("rawPassword");
    }
    @Test
    void shouldNotContinueCustomerCreationWhenUsernameAlreadyExists() {
        CustomerRequestDto requestDto = new CustomerRequestDto();
        requestDto.setUsername("existingUser");
        requestDto.setEmail("test@example.com");
        requestDto.setPhone("9876543210");
        requestDto.setPassword("password");

        when(userRepository.existsByUsername(requestDto.getUsername())).thenReturn(true);

        assertThrows(AlreadyExistsException.class, () -> customerService.createCustomer(requestDto));
        verify(userRepository).existsByUsername(requestDto.getUsername());
        verify(userRepository, never()).save(any(User.class));
        verify(customerRepository, never()).save(any(Customer.class));
        verify(passwordEncoder, never()).encode(anyString());
        verify(modelMapper, never()).map(any(), eq(User.class));
        verify(modelMapper, never()).map(any(), eq(Customer.class));
    }
    @Test
    void shouldNotContinueCustomerCreationWhenEmailAlreadyExists() {
        CustomerRequestDto requestDto = new CustomerRequestDto();
        requestDto.setUsername("newUser");
        requestDto.setEmail("existing@example.com");
        requestDto.setPhone("9876543210");
        requestDto.setPassword("password");

        when(userRepository.existsByUsername(requestDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(requestDto.getEmail())).thenReturn(true);

        assertThrows(AlreadyExistsException.class, () -> customerService.createCustomer(requestDto));

        verify(userRepository).existsByUsername(requestDto.getUsername());
        verify(customerRepository).existsByEmail(requestDto.getEmail());
        verify(customerRepository, never()).existsByPhone(requestDto.getPhone());
        verify(userRepository, never()).save(any(User.class));
        verify(customerRepository, never()).save(any(Customer.class));
        verify(passwordEncoder, never()).encode(anyString());
        verify(modelMapper, never()).map(any(), eq(User.class));
        verify(modelMapper, never()).map(any(), eq(Customer.class));
    }
    @Test
    void shouldNotContinueCustomerCreationWhenPhoneAlreadyExists() {
        CustomerRequestDto requestDto = new CustomerRequestDto();
        requestDto.setUsername("newUser");
        requestDto.setEmail("new@example.com");
        requestDto.setPhone("9876543210");
        requestDto.setPassword("password");

        when(userRepository.existsByUsername(requestDto.getUsername())).thenReturn(false);
        when(customerRepository.existsByEmail(requestDto.getEmail())).thenReturn(false);
        when(customerRepository.existsByPhone(requestDto.getPhone())).thenReturn(true);

        assertThrows(AlreadyExistsException.class, () -> customerService.createCustomer(requestDto));

        verify(userRepository).existsByUsername(requestDto.getUsername());
        verify(customerRepository).existsByEmail(requestDto.getEmail());
        verify(customerRepository).existsByPhone(requestDto.getPhone());
        verify(userRepository, never()).save(any(User.class));
        verify(customerRepository, never()).save(any(Customer.class));
        verify(passwordEncoder, never()).encode(anyString());
        verify(modelMapper, never()).map(any(), eq(User.class));
        verify(modelMapper, never()).map(any(), eq(Customer.class));
    }
}
