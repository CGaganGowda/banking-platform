package com.gagan.bank.controller;

import com.gagan.bank.dto.*;
import com.gagan.bank.enums.Channel;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.service.CompensationService;
import com.gagan.bank.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;


@WebMvcTest(
        controllers = TransactionController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class
)
public class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Mock
    private Authentication authentication;
    @MockitoBean
    private TransactionService transactionService;
    @MockitoBean
    private CompensationService compensationService;

    @Test
    void depositAmount_shouldReturn201Created() throws Exception {

        DepositRequestDto request = new DepositRequestDto();
        request.setAccountNumber("123456789012");
        request.setAmount(new BigDecimal("1000.00"));
        request.setRemarks("Cash deposit");
        request.setChannel(Channel.BRANCH);

        TransactionResponseDto response = new TransactionResponseDto();
        response.setReferenceNumber("TXN12345678ABCDEFGH");
        response.setTransactionId(1L);
        response.setTransactionType(TransactionType.DEPOSIT);
        response.setTransactionStatus(TransactionStatus.SUCCESS);
        response.setAmount(new BigDecimal("1000.00"));

        when(transactionService.deposit(any(DepositRequestDto.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountNumber": "123456789012",
                                    "amount": 1000.00,
                                    "remarks": "Cash deposit",
                                    "channel": "BRANCH"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceNumber").value("TXN12345678ABCDEFGH"))
                .andExpect(jsonPath("$.transactionId").value(1))
                .andExpect(jsonPath("$.transactionType").value("DEPOSIT"))
                .andExpect(jsonPath("$.transactionStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(1000.00));

        verify(transactionService).deposit(any(DepositRequestDto.class),any(Authentication.class));
    }
    @Test
    void withdrawAmount_shouldReturn201Created() throws Exception {

        WithdrawalRequestDto request = new WithdrawalRequestDto();
        request.setAccountNumber("123456789012");
        request.setAmount(new BigDecimal("1000.00"));
        request.setRemarks("Cash withdrawal");
        request.setChannel(Channel.ATM);

        TransactionResponseDto response = new TransactionResponseDto();
        response.setReferenceNumber("TXN12345678ABCDEFGH");
        response.setTransactionId(2L);
        response.setTransactionType(TransactionType.WITHDRAWAL);
        response.setTransactionStatus(TransactionStatus.SUCCESS);
        response.setAmount(new BigDecimal("1000.00"));

        when(transactionService.withdrawal(any(WithdrawalRequestDto.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/withdrawal").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000.00,
                                "remarks": "Cash withdrawal",
                                "channel": "ATM"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceNumber").value("TXN12345678ABCDEFGH"))
                .andExpect(jsonPath("$.transactionId").value(2))
                .andExpect(jsonPath("$.transactionType").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.transactionStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(1000.00));

        verify(transactionService).withdrawal(any(WithdrawalRequestDto.class),any(Authentication.class));
    }
    @Test
    void transferAmount_shouldReturn201Created() throws Exception {

        TransferRequestDto request = new TransferRequestDto();
        request.setSourceAccountNo("123456789012");
        request.setDestinationAccountNo("987654321098");
        request.setAmount(new BigDecimal("5000.00"));
        request.setRemarks("Fund transfer");
        request.setChannel(Channel.UPI);

        TransactionResponseDto response = new TransactionResponseDto();
        response.setReferenceNumber("TXN12345678ABCDEFGH");
        response.setTransactionId(3L);
        response.setTransactionType(TransactionType.TRANSFER);
        response.setTransactionStatus(TransactionStatus.SUCCESS);
        response.setAmount(new BigDecimal("5000.00"));
        response.setSourceAccountNumber("123456789012");
        response.setDestinationAccountNumber("987654321098");

        when(transactionService.transfer(any(TransferRequestDto.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "123456789012",
                                "destinationAccountNo": "987654321098",
                                "amount": 5000.00,
                                "remarks": "Fund transfer",
                                "channel": "UPI"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceNumber").value("TXN12345678ABCDEFGH"))
                .andExpect(jsonPath("$.transactionId").value(3))
                .andExpect(jsonPath("$.transactionType").value("TRANSFER"))
                .andExpect(jsonPath("$.transactionStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(5000.00))
                .andExpect(jsonPath("$.sourceAccountNumber").value("123456789012"))
                .andExpect(jsonPath("$.destinationAccountNumber").value("987654321098"));

        verify(transactionService).transfer(any(TransferRequestDto.class),any(Authentication.class));
    }
    @Test
    void refundAmount_shouldReturn201Created() throws Exception {
        RefundRequestDto request = new RefundRequestDto();
        request.setOriginalTransactionNo("TXN12345678ABCDEFGH");
        request.setRemarks("Customer refund");
        request.setChannel(Channel.BRANCH);

        TransactionResponseDto response = new TransactionResponseDto();
        response.setReferenceNumber("TXN87654321HGFEDCBA");
        response.setTransactionId(4L);
        response.setTransactionType(TransactionType.REFUND);
        response.setTransactionStatus(TransactionStatus.SUCCESS);
        response.setAmount(new BigDecimal("1000.00"));
        response.setOriginalTransactionId("TXN12345678ABCDEFGH");

        when(compensationService.refund(any(RefundRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/refund")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "originalTransactionNo": "TXN12345678ABCDEFGH",
                                "remarks": "Customer refund",
                                "channel": "BRANCH"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceNumber").value("TXN87654321HGFEDCBA"))
                .andExpect(jsonPath("$.transactionId").value(4))
                .andExpect(jsonPath("$.transactionType").value("REFUND"))
                .andExpect(jsonPath("$.transactionStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(1000.00))
                .andExpect(jsonPath("$.originalTransactionId").value("TXN12345678ABCDEFGH"));

        verify(compensationService).refund(any(RefundRequestDto.class));
    }
    @Test
    void reversalAmount_shouldReturn201Created() throws Exception {

        ReversalRequestDto request = new ReversalRequestDto();
        request.setOriginalTransactionNo("TXN12345678ABCDEFGH");
        request.setRemarks("Transaction reversal");
        request.setChannel(Channel.WEB);

        TransactionResponseDto response = new TransactionResponseDto();
        response.setReferenceNumber("TXN87654321HGFEDCBA");
        response.setTransactionId(5L);
        response.setTransactionType(TransactionType.REVERSAL);
        response.setTransactionStatus(TransactionStatus.SUCCESS);
        response.setAmount(new BigDecimal("1000.00"));
        response.setOriginalTransactionId("TXN12345678ABCDEFGH");

        when(compensationService.reversal(any(ReversalRequestDto.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/reversal")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "originalTransactionNo": "TXN12345678ABCDEFGH",
                                "remarks": "Transaction reversal",
                                "channel": "WEB"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceNumber").value("TXN87654321HGFEDCBA"))
                .andExpect(jsonPath("$.transactionId").value(5))
                .andExpect(jsonPath("$.transactionType").value("REVERSAL"))
                .andExpect(jsonPath("$.transactionStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(1000.00))
                .andExpect(jsonPath("$.originalTransactionId").value("TXN12345678ABCDEFGH"));

        verify(compensationService).reversal(any(ReversalRequestDto.class));
    }
    @Test
    void depositAmount_shouldReturn400_whenAccountNumberIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 1000.00,
                                "remarks": "Cash deposit",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenAccountNumberFormatIsInvalid() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "12345",
                                "amount": 1000.00,
                                "remarks": "Cash deposit",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenAmountIsZero() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 0,
                                "remarks": "Cash deposit",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenAmountIsNegative() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": -100.00,
                                "remarks": "Cash deposit",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenAmountExceedsAllowedIntegerDigits() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000000000000000.00,
                                "remarks": "Cash deposit",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenAmountHasMoreThanTwoDecimalPlaces() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000.123,
                                "remarks": "Cash deposit",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenRemarksIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000.00,
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenRemarksExceeds255Characters() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000.00,
                                "remarks": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                                "channel": "BRANCH"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void depositAmount_shouldReturn400_whenChannelIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/deposit").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000.00,
                                "remarks": "Cash deposit"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void withdrawAmount_shouldReturn201_whenRequestIsValid() throws Exception {

        TransactionResponseDto response = new TransactionResponseDto();

        when(transactionService.withdrawal(any(WithdrawalRequestDto.class),any(Authentication.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/transactions/withdrawal").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "accountNumber": "123456789012",
                                "amount": 1000.00,
                                "remarks": "Cash withdrawal",
                                "channel": "ATM"
                            }
                            """)).andExpect(status().isCreated());

        verify(transactionService).withdrawal(any(WithdrawalRequestDto.class),any(Authentication.class));
        verifyNoInteractions(compensationService);
    }
    @Test
    void withdrawAmount_shouldReturn400_whenAccountNumberIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/withdrawal").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 1000.00,
                                "remarks": "Cash withdrawal",
                                "channel": "ATM"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenSourceAccountNumberIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "destinationAccountNo": "987654321098",
                                "amount": 1000.00,
                                "remarks": "Account transfer",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenDestinationAccountNumberIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "123456789012",
                                "amount": 1000.00,
                                "remarks": "Account transfer",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenSourceAccountNumberFormatIsInvalid() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "12345",
                                "destinationAccountNo": "987654321098",
                                "amount": 1000.00,
                                "remarks": "Account transfer",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenDestinationAccountNumberFormatIsInvalid() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "123456789012",
                                "destinationAccountNo": "98765",
                                "amount": 1000.00,
                                "remarks": "Account transfer",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenAmountIsZero() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "123456789012",
                                "destinationAccountNo": "987654321098",
                                "amount": 0.00,
                                "remarks": "Account transfer",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenAmountIsBelowMinimum() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "123456789012",
                                "destinationAccountNo": "987654321098",
                                "amount": 0.001,
                                "remarks": "Account transfer",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void transferAmount_shouldReturn400_whenRemarksIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/transfer").principal(authentication)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sourceAccountNo": "123456789012",
                                "destinationAccountNo": "987654321098",
                                "amount": 1000.00,
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(transactionService);
        verifyNoInteractions(compensationService);
    }
    @Test
    void refundAmount_shouldReturn400_whenOriginalTransactionNoIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/refund")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "remarks": "Refund for failed transaction",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(compensationService);
        verifyNoInteractions(transactionService);
    }
    @Test
    void refundAmount_shouldReturn400_whenRemarksExceeds255Characters() throws Exception {

        String remarks = "a".repeat(256);

        mockMvc.perform(post("/api/v1/transactions/refund")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "originalTransactionNo": "TXN12345678ABCDEF12",
                                "remarks": "%s",
                                "channel": "UPI"
                            }
                            """.formatted(remarks))).andExpect(status().isBadRequest());

        verifyNoInteractions(compensationService);
        verifyNoInteractions(transactionService);
    }
    @Test
    void refundAmount_shouldReturn400_whenChannelIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/refund")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "originalTransactionNo": "TXN12345678ABCDEF12",
                                "remarks": "Refund for failed transaction"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(compensationService);
        verifyNoInteractions(transactionService);
    }
    @Test
    void reversalAmount_shouldReturn400_whenOriginalTransactionNoIsMissing() throws Exception {

        mockMvc.perform(post("/api/v1/transactions/reversal")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "remarks": "Reverse transaction",
                                "channel": "UPI"
                            }
                            """)).andExpect(status().isBadRequest());

        verifyNoInteractions(compensationService);
        verifyNoInteractions(transactionService);
    }
    @Test
    void reversalAmount_shouldReturn400_whenRemarksExceeds255Characters() throws Exception {

        String remarks = "a".repeat(256);

        mockMvc.perform(post("/api/v1/transactions/reversal")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "originalTransactionNo": "TXN12345678ABCDEF12",
                                "remarks": "%s",
                                "channel": "UPI"
                            }
                            """.formatted(remarks))).andExpect(status().isBadRequest());

        verifyNoInteractions(compensationService);
        verifyNoInteractions(transactionService);
    }

}
