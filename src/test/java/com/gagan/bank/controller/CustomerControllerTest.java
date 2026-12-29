package com.gagan.bank.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gagan.bank.dto.AddressRequestDto;
import com.gagan.bank.dto.CustomerRequestDto;
import com.gagan.bank.dto.CustomerResponseDto;
import com.gagan.bank.dto.UpdateCustomerDto;
import com.gagan.bank.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Objects;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = CustomerController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class
)
public class CustomerControllerTest {

    @MockitoBean
    private CustomerService customerService;
    @Mock
    private Authentication authentication;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerCustomer_shouldReturnCreated() throws Exception {

        CustomerRequestDto request = new CustomerRequestDto();
        request.setUsername("gaganc123");
        request.setPassword("Pass@123");
        request.setFirstName("Gagan");
        request.setLastName("Gowda");
        request.setEmail("gagan@example.com");
        request.setPhone("9876543210");

        CustomerResponseDto response = new CustomerResponseDto();
        response.setCustomerId(1L);
        response.setUsername("gaganc123");
        response.setFirstName("Gagan");
        response.setLastName("Gowda");
        response.setEmail("gagan@example.com");
        response.setPhone("9876543210");

        when(customerService.createCustomer(any(CustomerRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.username").value("gaganc123"))
                .andExpect(jsonPath("$.firstName").value("Gagan"))
                .andExpect(jsonPath("$.lastName").value("Gowda"))
                .andExpect(jsonPath("$.email").value("gagan@example.com"))
                .andExpect(jsonPath("$.phone").value("9876543210"));

        verify(customerService).createCustomer(any(CustomerRequestDto.class));
    }
    @Test
    void getCustomer_shouldReturnCustomerDetails() throws Exception {

        CustomerResponseDto response = new CustomerResponseDto();
        response.setCustomerId(1L);
        response.setUsername("gaganc123");
        response.setFirstName("Gagan");
        response.setLastName("Gowda");
        response.setEmail("gagan@example.com");
        response.setPhone("9876543210");

        when(customerService.getCustomer(1L,authentication)).thenReturn(response);

        mockMvc.perform(get("/api/v1/customers/{id}", 1L).principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.username").value("gaganc123"))
                .andExpect(jsonPath("$.firstName").value("Gagan"))
                .andExpect(jsonPath("$.lastName").value("Gowda"))
                .andExpect(jsonPath("$.email").value("gagan@example.com"))
                .andExpect(jsonPath("$.phone").value("9876543210"));

        verify(customerService).getCustomer(1L,authentication);
    }
    @Test
    void getAddress_shouldReturnCustomerAddress() throws Exception {

        AddressRequestDto response = new AddressRequestDto();
        response.setAddress1("123 Main Street");
        response.setAddress2("Apartment 4B");
        response.setCity("Bengaluru");
        response.setState("Karnataka");
        response.setCountry("India");
        response.setZipcode("560001");

        when(customerService.getAddressOfCustomer(1L,authentication)).thenReturn(response);

        mockMvc.perform(get("/api/v1/customers/{id}/address", 1L).principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address1").value("123 Main Street"))
                .andExpect(jsonPath("$.address2").value("Apartment 4B"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.state").value("Karnataka"))
                .andExpect(jsonPath("$.country").value("India"))
                .andExpect(jsonPath("$.zipcode").value("560001"));

        verify(customerService).getAddressOfCustomer(1L,authentication);
    }
    @Test
    void getAllCustomers_shouldUseDefaultPaginationAndReturnCustomers() throws Exception {

        CustomerResponseDto customer = new CustomerResponseDto();
        customer.setCustomerId(1L);
        customer.setUsername("gaganc123");
        customer.setFirstName("Gagan");
        customer.setLastName("Gowda");
        customer.setEmail("gagan@example.com");
        customer.setPhone("9876543210");

        Page<CustomerResponseDto> page = new PageImpl<>(List.of(customer));

        when(customerService.getAllCustomers(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].customerId").value(1))
                .andExpect(jsonPath("$.content[0].username").value("gaganc123"))
                .andExpect(jsonPath("$.content[0].firstName").value("Gagan"))
                .andExpect(jsonPath("$.content[0].lastName").value("Gowda"))
                .andExpect(jsonPath("$.content[0].email").value("gagan@example.com"))
                .andExpect(jsonPath("$.content[0].phone").value("9876543210"));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(customerService).getAllCustomers(pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals(Sort.Direction.ASC, Objects.requireNonNull(pageable.getSort().getOrderFor("id")).getDirection());
    }
    @Test
    void getAllCustomers_shouldApplyExplicitPaginationAndSorting() throws Exception {

        mockMvc.perform(get("/api/v1/customers")
                        .param("page", "2")
                        .param("size", "5")
                        .param("sort", "id")
                        .param("direction", "desc")).andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        verify(customerService).getAllCustomers(captor.capture());

        Pageable pageable = captor.getValue();

        assertEquals(2, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, Objects.requireNonNull(pageable.getSort().getOrderFor("id")).getDirection());
    }

    @Test
    void getAllCustomers_shouldRejectInvalidSortDirection() throws Exception {

        mockMvc.perform(get("/api/v1/customers")
                        .param("sort", "id")
                        .param("direction", "sideways")).andExpect(status().isBadRequest());

        verify(customerService, never()).getAllCustomers(any(Pageable.class));
    }

    @Test
    void getAllCustomers_shouldRejectUnsupportedSortField() throws Exception {

        mockMvc.perform(get("/api/v1/customers").param("sort", "firstName")).andExpect(status().isBadRequest());

        verify(customerService, never()).getAllCustomers(any(Pageable.class));
    }
    @Test
    void registerCustomer_shouldReturnBadRequest_whenUsernameIsMissing() throws Exception {

        String request = """
            {
                "password": "Pass123!@",
                "firstName": "Gagan",
                "lastName": "Gowda",
                "email": "gagan@example.com",
                "phone": "9876543210"
            }
            """;

        mockMvc.perform(post("/api/v1/customers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).createCustomer(any(CustomerRequestDto.class));
    }
    @Test
    void updateCustomer_shouldReturnUpdatedCustomer() throws Exception {

        CustomerResponseDto response = new CustomerResponseDto();
        response.setCustomerId(1L);
        response.setUsername("gaganc123");
        response.setFirstName("Gagan");
        response.setLastName("Kumar");
        response.setEmail("gagan@example.com");
        response.setPhone("9876543210");

        when(customerService.updateCustomer(eq(1L), any(UpdateCustomerDto.class),any(Authentication.class))).thenReturn(response);

        String request = """
            {
                "firstName": "Gagan",
                "lastName": "Kumar"
            }
            """;

        mockMvc.perform(patch("/api/v1/customers/{id}", 1L).principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.firstName").value("Gagan"))
                .andExpect(jsonPath("$.lastName").value("Kumar"))
                .andExpect(jsonPath("$.username").value("gaganc123"))
                .andExpect(jsonPath("$.email").value("gagan@example.com"))
                .andExpect(jsonPath("$.phone").value("9876543210"));

        verify(customerService).updateCustomer(eq(1L), any(UpdateCustomerDto.class),any(Authentication.class));
    }
    @Test
    void updateCustomer_shouldReturnBadRequest_whenFirstNameIsMissing() throws Exception {

        String request = """
            {
                "lastName": "Kumar"
            }
            """;

        mockMvc.perform(patch("/api/v1/customers/{id}", 1L).principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).updateCustomer(anyLong(), any(UpdateCustomerDto.class),any(Authentication.class));
    }
    @Test
    void updateCustomerAddress_shouldReturnUpdatedCustomer() throws Exception {

        CustomerResponseDto response = new CustomerResponseDto();
        response.setCustomerId(1L);
        response.setUsername("gaganc123");
        response.setFirstName("Gagan");
        response.setLastName("Gowda");
        response.setEmail("gagan@example.com");
        response.setPhone("9876543210");

        when(customerService.updateAddress(eq(1L), any(AddressRequestDto.class),any(Authentication.class))).thenReturn(response);

        String request = """
            {
                "address1": "123 Main Street",
                "address2": "Apartment 4B",
                "city": "Bengaluru",
                "state": "Karnataka",
                "country": "India",
                "zipcode": "560001"
            }
            """;

        mockMvc.perform(patch("/api/v1/customers/{id}/address", 1L).principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.username").value("gaganc123"))
                .andExpect(jsonPath("$.firstName").value("Gagan"))
                .andExpect(jsonPath("$.lastName").value("Gowda"));

        verify(customerService).updateAddress(eq(1L), any(AddressRequestDto.class),any(Authentication.class));
    }
    @Test
    void updateCustomerAddress_shouldReturnBadRequest_whenAddress1IsMissing() throws Exception {

        String request = """
            {
                "city": "Bengaluru",
                "state": "Karnataka",
                "country": "India",
                "zipcode": "560001"
            }
            """;

        mockMvc.perform(patch("/api/v1/customers/{id}/address", 1L).principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).updateAddress(anyLong(),any(AddressRequestDto.class),any(Authentication.class));
    }

}
