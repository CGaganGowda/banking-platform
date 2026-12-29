package com.gagan.bank.service;

import com.gagan.bank.dto.TransactionDetailsResponseDto;
import com.gagan.bank.dto.TransactionPageResponseDto;
import com.gagan.bank.dto.TransactionSearchRequestDto;
import com.gagan.bank.dto.TransactionSummaryResponseDto;
import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.exception.InvalidRequestException;
import com.gagan.bank.exception.TransactionNotFoundException;
import com.gagan.bank.mapper.TransactionQueryMapper;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.validation.technical.TechnicalValidationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TransactionQueryServiceImplTest {

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private Authentication authentication;
    @Mock
    private TransactionQueryMapper queryMapper;
    @InjectMocks
    private TransactionQueryServiceImpl transactionQueryService;
    @Mock
    private TechnicalValidationService  technicalValidationService;

    @Test
    void shouldSearchTransactionByIdSuccessfully() {
        Long transactionId = 1L;

        Transaction transaction = mock(Transaction.class);
        Account sourceAccount = mock(Account.class);
        Customer customer = mock(Customer.class);
        User user = mock(User.class);
        TransactionDetailsResponseDto responseDto = mock(TransactionDetailsResponseDto.class);

        when(authentication.getName()).thenReturn("customer1");
        when(transaction.getSourceAccount()).thenReturn(sourceAccount);
        when(sourceAccount.getCustomer()).thenReturn(customer);
        when(customer.getUser()).thenReturn(user);
        when(user.getUsername()).thenReturn("customer1");
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        when(queryMapper.toTransactionDetailsResponseDto(transaction)).thenReturn(responseDto);

        TransactionDetailsResponseDto result = transactionQueryService.searchById(transactionId,authentication);

        assertSame(responseDto, result);
        verify(transactionRepository).findById(transactionId);
        verify(queryMapper).toTransactionDetailsResponseDto(transaction);
    }
    @Test
    void shouldThrowTransactionNotFoundExceptionWhenTransactionDoesNotExist() {
        Long transactionId = 999L;

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class, () -> transactionQueryService.searchById(transactionId,authentication));

        verify(transactionRepository).findById(transactionId);
        verifyNoInteractions(queryMapper);
    }
    @Test
    void shouldSearchTransactionByReferenceNumberSuccessfully() {
        String referenceNo = "TXN12345678ABC12345";

        Transaction transaction = mock(Transaction.class);
        Account sourceAccount = mock(Account.class);
        Customer customer = mock(Customer.class);
        User user = mock(User.class);
        TransactionDetailsResponseDto responseDto = mock(TransactionDetailsResponseDto.class);

        when(transactionRepository.findByReferenceNumber(referenceNo)).thenReturn(Optional.of(transaction));
        when(authentication.getName()).thenReturn("customer1");
        when(transaction.getSourceAccount()).thenReturn(sourceAccount);
        when(sourceAccount.getCustomer()).thenReturn(customer);
        when(customer.getUser()).thenReturn(user);
        when(user.getUsername()).thenReturn("customer1");
        when(queryMapper.toTransactionDetailsResponseDto(transaction)).thenReturn(responseDto);

        TransactionDetailsResponseDto result = transactionQueryService.searchByReferenceNo(referenceNo,authentication);

        assertSame(responseDto, result);
        verify(technicalValidationService).validateReferenceNo(referenceNo);
        verify(transactionRepository).findByReferenceNumber(referenceNo);
        verify(queryMapper).toTransactionDetailsResponseDto(transaction);
    }
    @Test
    void shouldThrowTransactionNotFoundExceptionWhenReferenceNumberDoesNotExist() {
        String referenceNo = "TXN12345678ABC12345";

        when(transactionRepository.findByReferenceNumber(referenceNo)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class, () -> transactionQueryService.searchByReferenceNo(referenceNo,authentication));

        verify(technicalValidationService).validateReferenceNo(referenceNo);
        verify(transactionRepository).findByReferenceNumber(referenceNo);
        verifyNoInteractions(queryMapper);
    }
    @Test
    void shouldNotSearchWhenReferenceNumberValidationFails() {
        String referenceNo = "INVALID";

        doThrow(new InvalidRequestException("Invalid reference number")).when(technicalValidationService).validateReferenceNo(referenceNo);

        assertThrows(InvalidRequestException.class, () -> transactionQueryService.searchByReferenceNo(referenceNo,authentication));

        verify(technicalValidationService).validateReferenceNo(referenceNo);
        verifyNoInteractions(transactionRepository, queryMapper);
    }
    @Test
    void shouldSearchTransactionsSuccessfullyWithoutFilters() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();
        Pageable pageable = PageRequest.of(0, 10);

        Page<Transaction> transactionPage = new PageImpl<>(List.of(mock(Transaction.class)), pageable, 1);

        TransactionPageResponseDto<TransactionSummaryResponseDto> responseDto = mock(TransactionPageResponseDto.class);

        when(transactionRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(transactionPage);

        when(queryMapper.toPageResponse(transactionPage)).thenReturn(responseDto);

        TransactionPageResponseDto<TransactionSummaryResponseDto> result = transactionQueryService.search(request, pageable,authentication);

        assertSame(responseDto, result);
        verify(transactionRepository).findAll(any(Specification.class), eq(pageable));
        verify(queryMapper).toPageResponse(transactionPage);
    }
    @Test
    void shouldThrowInvalidRequestExceptionWhenFromDateIsAfterToDate() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();

        LocalDateTime fromDate = LocalDateTime.of(2026, 9, 15, 10, 0);
        LocalDateTime toDate = LocalDateTime.of(2026, 9, 14, 10, 0);

        request.setFromDate(fromDate);
        request.setToDate(toDate);

        Pageable pageable = PageRequest.of(0, 10);

        assertThrows(InvalidRequestException.class, () -> transactionQueryService.search(request, pageable,authentication));

        verifyNoInteractions(transactionRepository, queryMapper);
    }
    @Test
    void shouldThrowInvalidRequestExceptionWhenMinAmountIsGreaterThanMaxAmount() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();

        request.setMinAmount(new BigDecimal("5000.00"));
        request.setMaxAmount(new BigDecimal("1000.00"));

        Pageable pageable = PageRequest.of(0, 10);

        assertThrows(InvalidRequestException.class, () -> transactionQueryService.search(request, pageable,authentication));

        verifyNoInteractions(transactionRepository, queryMapper);
    }
    @Test
    void shouldThrowInvalidRequestExceptionWhenCustomerIdIsNotGreaterThanZero() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();

        request.setCustomerId(0L);

        Pageable pageable = PageRequest.of(0, 10);

        assertThrows(InvalidRequestException.class, () -> transactionQueryService.search(request, pageable,authentication));

        verifyNoInteractions(transactionRepository, queryMapper);
    }
    @Test
    void shouldThrowInvalidRequestExceptionWhenSortFieldIsNotAllowed() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();

        Pageable pageable = PageRequest.of(0, 10, Sort.by("invalidField"));

        assertThrows(InvalidRequestException.class, () -> transactionQueryService.search(request, pageable,authentication));

        verifyNoInteractions(transactionRepository, queryMapper);
    }
    @Test
    void shouldSearchTransactionsWhenSortFieldIsAllowed() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();

        Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());

        Page<Transaction> transactionPage = new PageImpl<>(List.of(), pageable, 0);

        TransactionPageResponseDto<TransactionSummaryResponseDto> responseDto = mock(TransactionPageResponseDto.class);

        when(transactionRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(transactionPage);

        when(queryMapper.toPageResponse(transactionPage)).thenReturn(responseDto);

        TransactionPageResponseDto<TransactionSummaryResponseDto> result = transactionQueryService.search(request, pageable,authentication);

        assertSame(responseDto, result);
        verify(transactionRepository).findAll(any(Specification.class), eq(pageable));
        verify(queryMapper).toPageResponse(transactionPage);
    }
    @Test
    void shouldBuildSpecificationAndSearchWhenAllFiltersAreProvided() {
        TransactionSearchRequestDto request = new TransactionSearchRequestDto();

        request.setAccountNumber("123456789012");
        request.setCustomerId(10L);
        request.setTransactionType(TransactionType.TRANSFER);
        request.setTransactionStatus(TransactionStatus.SUCCESS);

        request.setFromDate(LocalDateTime.of(2026, 9, 1, 0, 0));
        request.setToDate(LocalDateTime.of(2026, 9, 15, 23, 59));

        request.setMinAmount(new BigDecimal("1000.00"));
        request.setMaxAmount(new BigDecimal("10000.00"));

        Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());

        Page<Transaction> transactionPage = new PageImpl<>(List.of(), pageable, 0);

        TransactionPageResponseDto<TransactionSummaryResponseDto> responseDto = mock(TransactionPageResponseDto.class);

        when(transactionRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(transactionPage);

        when(queryMapper.toPageResponse(transactionPage)).thenReturn(responseDto);

        TransactionPageResponseDto<TransactionSummaryResponseDto> result = transactionQueryService.search(request, pageable,authentication);

        assertSame(responseDto, result);
        verify(transactionRepository).findAll(any(Specification.class), eq(pageable));
        verify(queryMapper).toPageResponse(transactionPage);
    }

    @Test
    void searchById_shouldRejectNonOwner() {
        Long transactionId = 1L;

        Transaction transaction = mock(Transaction.class);
        Account sourceAccount = mock(Account.class);
        Customer customer = mock(Customer.class);
        User user = mock(User.class);

        when(authentication.getName()).thenReturn("customer2");

        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        when(transaction.getSourceAccount()).thenReturn(sourceAccount);
        when(sourceAccount.getCustomer()).thenReturn(customer);
        when(customer.getUser()).thenReturn(user);
        when(user.getUsername()).thenReturn("customer1");

        assertThrows(AccessDeniedException.class, () -> transactionQueryService.searchById(transactionId, authentication));

        verify(transactionRepository).findById(transactionId);
        verify(queryMapper, never()).toTransactionDetailsResponseDto(any(Transaction.class));
    }

    @Test
    void searchByReferenceNumber_shouldRejectNonOwner() {
        String referenceNo = "TXN12345678ABC12345";

        Transaction transaction = mock(Transaction.class);
        Account sourceAccount = mock(Account.class);
        Customer customer = mock(Customer.class);
        User user = mock(User.class);

        when(authentication.getName()).thenReturn("customer2");

        when(transactionRepository.findByReferenceNumber(referenceNo)).thenReturn(Optional.of(transaction));

        when(transaction.getSourceAccount()).thenReturn(sourceAccount);
        when(sourceAccount.getCustomer()).thenReturn(customer);
        when(customer.getUser()).thenReturn(user);
        when(user.getUsername()).thenReturn("customer1");

        assertThrows(AccessDeniedException.class, () -> transactionQueryService.searchByReferenceNo(referenceNo, authentication));

        verify(technicalValidationService).validateReferenceNo(referenceNo);
        verify(transactionRepository).findByReferenceNumber(referenceNo);
        verify(queryMapper, never()).toTransactionDetailsResponseDto(any(Transaction.class));
    }

    @Test
    void searchById_shouldAllowAdminToAccessAnyTransaction() {
        Long transactionId = 1L;

        Transaction transaction = mock(Transaction.class);
        TransactionDetailsResponseDto responseDto = mock(TransactionDetailsResponseDto.class);

        when(authentication.getAuthorities()).thenReturn((Collection) List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));

        when(queryMapper.toTransactionDetailsResponseDto(transaction)).thenReturn(responseDto);

        TransactionDetailsResponseDto result = transactionQueryService.searchById(transactionId, authentication);

        assertSame(responseDto, result);

        verify(transactionRepository).findById(transactionId);
        verify(queryMapper).toTransactionDetailsResponseDto(transaction);
    }

    @Test
    void searchByReferenceNo_shouldAllowAdminToAccessAnyTransaction() {
        String referenceNo = "TXN20260926O0ALP9GC";

        Transaction transaction = mock(Transaction.class);
        TransactionDetailsResponseDto responseDto = mock(TransactionDetailsResponseDto.class);

        when(authentication.getAuthorities()).thenReturn((Collection) List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        when(transactionRepository.findByReferenceNumber(referenceNo)).thenReturn(Optional.of(transaction));

        when(queryMapper.toTransactionDetailsResponseDto(transaction)).thenReturn(responseDto);

        TransactionDetailsResponseDto result = transactionQueryService.searchByReferenceNo(referenceNo, authentication);

        assertSame(responseDto, result);

        verify(technicalValidationService).validateReferenceNo(referenceNo);
        verify(transactionRepository).findByReferenceNumber(referenceNo);
        verify(queryMapper).toTransactionDetailsResponseDto(transaction);
    }
}
