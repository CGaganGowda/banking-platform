package com.gagan.bank.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gagan.bank.dto.AccountCreateRequestDto;
import com.gagan.bank.dto.AccountCreateResponseDto;
import com.gagan.bank.dto.AccountDto;
import com.gagan.bank.dto.AccountStatusUpdateDto;
import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.enums.AccountType;
import com.gagan.bank.exception.AccountNotFoundException;
import com.gagan.bank.service.AccountService;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(
        controllers = AccountController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class
)
public class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Mock
    private Authentication authentication;
    @MockitoBean
    private AccountService accountService;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCreateAccountAndReturnCreated() throws Exception {

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("1000.00"));
        request.setCustomer_id(1L);

        AccountCreateResponseDto response = new AccountCreateResponseDto();

        when(accountService.createAccount(any(AccountCreateRequestDto.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/accounts").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        verify(accountService).createAccount(any(AccountCreateRequestDto.class),any(Authentication.class));
    }
    @Test
    void shouldGetAccountDetailsAndReturnOk() throws Exception {

        String accountNo = "ACC001";

        AccountDto response = new AccountDto();

        when(authentication.getName()).thenReturn("test");
        when(accountService.getAccount(accountNo, authentication)).thenReturn(response);

        mockMvc.perform(get("/api/v1/accounts/{accountNo}", accountNo).principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        verify(accountService).getAccount(accountNo, authentication);
    }
    @Test
    void shouldGetAllAccountsOfCustomerWithDefaultPagination() throws Exception {

        Long customerId = 1L;

        AccountDto accountDto = new AccountDto();
        accountDto.setAccountNumber("123456789012");
        accountDto.setAccountType(AccountType.SAVINGS);
        accountDto.setAccountStatus(AccountStatus.ACTIVE);
        accountDto.setBalance(new BigDecimal("5000.00"));
        accountDto.setCustomer_id(customerId);

        Page<AccountDto> response = new PageImpl<>(List.of(accountDto));

        when(accountService.getAllAccounts(eq(customerId), any(Pageable.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("customerId", customerId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(accountService).getAllAccounts(eq(customerId), pageableCaptor.capture(),any(Authentication.class));

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals("customerId", Objects.requireNonNull(pageable.getSort().getOrderFor("customerId")).getProperty());
        assertEquals(Sort.Direction.ASC, Objects.requireNonNull(pageable.getSort().getOrderFor("customerId")).getDirection());
    }
    @Test
    void shouldGetAllAccountsWithExplicitPaginationAndDescendingSort() throws Exception {

        Long customerId = 1L;

        Page<AccountDto> response = new PageImpl<>(List.of());

        when(accountService.getAllAccounts(eq(customerId), any(Pageable.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("customerId", customerId.toString())
                        .param("page", "2")
                        .param("size", "5")
                        .param("sort", "balance")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(content().json(objectMapper.writeValueAsString(response)));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(accountService).getAllAccounts(eq(customerId), pageableCaptor.capture(),any(Authentication.class));

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(2, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());

        assertEquals("balance", Objects.requireNonNull(pageable.getSort().getOrderFor("balance")).getProperty());

        assertEquals(Sort.Direction.DESC, Objects.requireNonNull(pageable.getSort().getOrderFor("balance")).getDirection());
    }
    @Test
    void shouldTreatDirectionAsCaseInsensitive() throws Exception {

        Long customerId = 1L;

        Page<AccountDto> response = new PageImpl<>(List.of());

        when(accountService.getAllAccounts(eq(customerId), any(Pageable.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("customerId", customerId.toString())
                        .param("direction", "DESC"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(accountService).getAllAccounts(eq(customerId), pageableCaptor.capture(),any(Authentication.class));

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(Sort.Direction.DESC, Objects.requireNonNull(pageable.getSort().getOrderFor("customerId")).getDirection());
    }
    @Test
    void shouldReturnBadRequestWhenPageRequestedIsLessThan0() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                .param("page","-1"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }
    @Test
    void shouldReturnBadRequestWhenSizeRequestedIs0() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("size","0"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void shouldReturnBadRequestWhenSizeRequestedIsGreaterThan100() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("size","101"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void shouldReturnBadRequestWhenCustomerIdIsMissing() throws Exception {

        mockMvc.perform(get("/api/v1/accounts")).andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
    @Test
    void shouldReturnBadRequestWhenCustomerIdIsNotNumeric() throws Exception {

        mockMvc.perform(get("/api/v1/accounts")
                        .param("customerId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
    @Test
    void shouldUseAscendingSortWhenDirectionIsNotDesc() throws Exception {

        Long customerId = 1L;

        Page<AccountDto> response = new PageImpl<>(List.of());

        when(accountService.getAllAccounts(eq(customerId), any(Pageable.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("customerId", customerId.toString())
                        .param("direction", "random"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(accountService).getAllAccounts(eq(customerId), pageableCaptor.capture(),any(Authentication.class));

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(Sort.Direction.ASC, Objects.requireNonNull(pageable.getSort().getOrderFor("customerId")).getDirection());
    }
    @Test
    void shouldReturnBadRequestWhenAmountIsMissing() throws Exception {

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setAccountType(AccountType.SAVINGS);
        request.setCustomer_id(1L);

        mockMvc.perform(post("/api/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
    @Test
    void shouldReturnBadRequestWhenAmountIsNegative() throws Exception {

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("-100.00"));
        request.setCustomer_id(1L);

        mockMvc.perform(post("/api/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
    @Test
    void shouldReturnBadRequestWhenCustomerIdIsZero() throws Exception {

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("1000.00"));
        request.setCustomer_id(0L);

        mockMvc.perform(post("/api/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
    @Test
    void shouldReturnBadRequestWhenAmountExceedsMaximumIntegerDigits() throws Exception {

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("1000000000000000.00"));
        request.setCustomer_id(1L);

        mockMvc.perform(post("/api/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
    @Test
    void shouldCloseAccountAndReturnNoContent() throws Exception {
        String accountNumber = "123456789012";

        mockMvc.perform(patch("/api/v1/accounts/{accountNumber}/close", accountNumber)
                        .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(accountService).closeAccount(accountNumber);
    }
    @Test
    void shouldUpdateAccountStatusAndReturnOk() throws Exception {
        AccountStatusUpdateDto request = new AccountStatusUpdateDto();
        request.setAccountNumber("123456789012");
        request.setAccountStatus(AccountStatus.FROZEN);

        AccountDto response = new AccountDto();
        response.setAccountNumber("123456789012");
        response.setAccountType(AccountType.SAVINGS);
        response.setAccountStatus(AccountStatus.FROZEN);
        response.setBalance(new BigDecimal("5000.00"));
        response.setCustomer_id(1L);

        when(accountService.updateAccountStatus(any(AccountStatusUpdateDto.class))).thenReturn(response);

        mockMvc.perform(patch("/api/v1/accounts/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().json(
                        objectMapper.writeValueAsString(response)));

        verify(accountService).updateAccountStatus(any(AccountStatusUpdateDto.class));
    }
    @Test
    void shouldReturnBadRequestWhenStatusUpdateAccountNumberIsInvalid() throws Exception {
        AccountStatusUpdateDto request = new AccountStatusUpdateDto();
        request.setAccountNumber("12345");
        request.setAccountStatus(AccountStatus.FROZEN);

        mockMvc.perform(patch("/api/v1/accounts/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldReturnNotFoundWhenAccountDoesNotExist() throws Exception {

        String accountNumber = "123456789012";

        when(accountService.getAccount(eq(accountNumber), any(Authentication.class)))
                .thenThrow(new AccountNotFoundException("Account not found"));

        mockMvc.perform(get("/api/v1/accounts/{accountNumber}", accountNumber).principal(authentication))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Account not found"))
                .andExpect(jsonPath("$.errorCode").value("ACCOUNT_NOT_FOUND"))
                .andExpect(jsonPath("$.details").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        verify(accountService).getAccount(eq(accountNumber), any(Authentication.class));
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyContainsMalformedJson() throws Exception {

        mockMvc.perform(post("/api/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountType": "SAVINGS",
                                "amount": 1000.00,
                                "customer_id":
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }


    @Test
    void shouldReturnValidationErrorsWhenAccountCreationRequestIsInvalid() throws Exception {

        AccountCreateRequestDto request = new AccountCreateRequestDto();
        request.setAccountType(AccountType.SAVINGS);
        request.setAmount(new BigDecimal("-100.00"));
        request.setCustomer_id(1L);

        mockMvc.perform(post("/api/v1/accounts")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.amount").exists());

        verifyNoInteractions(accountService);
    }


    @Test
    void shouldReturnInternalServerErrorWhenUnexpectedExceptionOccurs() throws Exception {

        String accountNumber = "123456789012";

        when(accountService.getAccount(eq(accountNumber), any(Authentication.class)))
                .thenThrow(new RuntimeException("Simulated unexpected failure"));

        mockMvc.perform(get("/api/v1/accounts/{accountNumber}", accountNumber)
                        .principal(authentication))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message")
                        .value("An unexpected error occurred. Please try again later."))
                .andExpect(jsonPath("$.errorCode")
                        .value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.details").exists())
                .andExpect(jsonPath("$.timestamp").exists());

        verify(accountService).getAccount(eq(accountNumber), any(Authentication.class));
    }
    @Test
    void shouldReturnBadRequestWhenSortFieldIsNotAllowed() throws Exception {

        mockMvc.perform(get("/api/v1/accounts").principal(authentication)
                        .param("customerId", "1")
                        .param("sort", "customer.user.password"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
}
