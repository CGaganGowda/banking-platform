package com.gagan.bank.controller;

import com.gagan.bank.dto.TransactionDetailsResponseDto;
import com.gagan.bank.dto.TransactionPageResponseDto;
import com.gagan.bank.dto.TransactionSearchRequestDto;
import com.gagan.bank.dto.TransactionSummaryResponseDto;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.service.TransactionQueryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = TransactionQueryController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class
)
public class TransactionQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Mock
    private Authentication authentication;
    @MockitoBean
    private TransactionQueryService transactionQueryService;

    @Test
    void searchId_shouldReturn200AndTransactionDetails() throws Exception {

        Long transactionId = 1L;

        TransactionDetailsResponseDto responseDto = new TransactionDetailsResponseDto();

        when(transactionQueryService.searchById(eq(transactionId),any(Authentication.class))).thenReturn(responseDto);

        mockMvc.perform(get("/api/v1/transactions/{transactionId}", transactionId).principal(authentication)).andExpect(status().isOk());

        verify(transactionQueryService).searchById(eq(transactionId),any(Authentication.class));
    }
    @Test
    void searchByReferenceNo_shouldReturn200AndTransactionDetails() throws Exception {

        String referenceNo = "TXN12345678ABC12345";

        TransactionDetailsResponseDto responseDto = new TransactionDetailsResponseDto();

        when(transactionQueryService.searchByReferenceNo(eq(referenceNo),any(Authentication.class))).thenReturn(responseDto);

        mockMvc.perform(get("/api/v1/transactions/reference/{referenceNo}", referenceNo).principal(authentication)).andExpect(status().isOk());

        verify(transactionQueryService).searchByReferenceNo(eq(referenceNo),any(Authentication.class));
    }
    @Test
    void searchByParams_shouldReturn200WithDefaultPageable() throws Exception {

        TransactionPageResponseDto<TransactionSummaryResponseDto> responseDto = new TransactionPageResponseDto<>();

        when(transactionQueryService.search(any(TransactionSearchRequestDto.class), any(Pageable.class),any(Authentication.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/transactions/search").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                            }
                            """)).andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(transactionQueryService).search(any(TransactionSearchRequestDto.class), pageableCaptor.capture(),any(Authentication.class));

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, Objects.requireNonNull(pageable.getSort().getOrderFor("createdAt")).getDirection());
    }
    @Test
    void searchByParams_shouldPassCustomPageableToService() throws Exception {

        TransactionPageResponseDto<TransactionSummaryResponseDto> responseDto = new TransactionPageResponseDto<>();

        when(transactionQueryService.search(any(TransactionSearchRequestDto.class), any(Pageable.class),any(Authentication.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/transactions/search").principal(authentication)
                        .param("page", "2")
                        .param("size", "10")
                        .param("sort", "amount,asc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                            }
                            """)).andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        verify(transactionQueryService).search(any(TransactionSearchRequestDto.class), pageableCaptor.capture(),any(Authentication.class));

        Pageable pageable = pageableCaptor.getValue();

        assertEquals(2, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        assertEquals(Sort.Direction.ASC, Objects.requireNonNull(pageable.getSort().getOrderFor("amount")).getDirection());
    }
    @Test
    void searchByParams_shouldReturn400ForInvalidAccountNumber() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/search").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "12345"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionQueryService);
    }
    @Test
    void searchByParams_shouldPassSearchCriteriaToService() throws Exception {

        TransactionPageResponseDto<TransactionSummaryResponseDto> responseDto = new TransactionPageResponseDto<>();

        when(transactionQueryService.search(any(TransactionSearchRequestDto.class), any(Pageable.class),any(Authentication.class))).thenReturn(responseDto);

        mockMvc.perform(post("/api/v1/transactions/search").principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "customerId": 101,
                                "transactionType": "TRANSFER",
                                "transactionStatus": "SUCCESS",
                                "minAmount": 100.00,
                                "maxAmount": 5000.00,
                                "fromDate": "2026-01-01T00:00:00",
                                "toDate": "2026-01-31T23:59:59"
                            }
                            """)).andExpect(status().isOk());

        ArgumentCaptor<TransactionSearchRequestDto> requestCaptor = ArgumentCaptor.forClass(TransactionSearchRequestDto.class);

        verify(transactionQueryService).search(requestCaptor.capture(), any(Pageable.class),any(Authentication.class));

        TransactionSearchRequestDto capturedRequest = requestCaptor.getValue();

        assertEquals("123456789012", capturedRequest.getAccountNumber());
        assertEquals(101L, capturedRequest.getCustomerId());
        assertEquals(TransactionType.TRANSFER, capturedRequest.getTransactionType());
        assertEquals(TransactionStatus.SUCCESS, capturedRequest.getTransactionStatus());
        assertEquals(new BigDecimal("100.00"), capturedRequest.getMinAmount());
        assertEquals(new BigDecimal("5000.00"), capturedRequest.getMaxAmount());
        assertEquals(LocalDateTime.parse("2026-01-01T00:00:00"), capturedRequest.getFromDate());
        assertEquals(LocalDateTime.parse("2026-01-31T23:59:59"), capturedRequest.getToDate());
    }
    @Test
    void searchId_shouldReturn400ForInvalidTransactionId() throws Exception {

        mockMvc.perform(get("/api/v1/transactions/{transactionId}", "abc").principal(authentication)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionQueryService);
    }
    @Test
    void searchId_shouldPassNegativeTransactionIdToService() throws Exception {

        Long transactionId = -1L;

        TransactionDetailsResponseDto responseDto = new TransactionDetailsResponseDto();

        when(transactionQueryService.searchById(eq(transactionId),any(Authentication.class))).thenReturn(responseDto);

        mockMvc.perform(get("/api/v1/transactions/{transactionId}", transactionId).principal(authentication)).andExpect(status().isOk());

        verify(transactionQueryService).searchById(eq(transactionId),any(Authentication.class));
    }
}
