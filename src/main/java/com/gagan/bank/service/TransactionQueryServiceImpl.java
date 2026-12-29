package com.gagan.bank.service;

import com.gagan.bank.dto.TransactionDetailsResponseDto;
import com.gagan.bank.dto.TransactionPageResponseDto;
import com.gagan.bank.dto.TransactionSearchRequestDto;
import com.gagan.bank.dto.TransactionSummaryResponseDto;
import com.gagan.bank.exception.InvalidRequestException;
import com.gagan.bank.exception.TransactionNotFoundException;
import com.gagan.bank.mapper.TransactionQueryMapper;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.security.AuthenticationUtils;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.specification.TransactionSpecification;
import com.gagan.bank.validation.technical.TechnicalValidationService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@AllArgsConstructor
@Transactional(readOnly = true)
@Service
public class TransactionQueryServiceImpl implements TransactionQueryService {

    private TransactionRepository transactionRepository;
    private TechnicalValidationService technicalValidationService;
    private TransactionQueryMapper queryMapper;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "transactionId",
            "referenceNumber",
            "amount",
            "transactionType",
            "transactionStatus",
            "createdAt",
            "completedAt"
    );

    @Override
    public TransactionDetailsResponseDto searchById(Long transactionId, Authentication authentication) {
        Transaction transaction = transactionRepository.findById(transactionId).orElseThrow(
                () -> new TransactionNotFoundException("Transaction Not Found with  id: " + transactionId)
        );

        assertCanView(transaction, authentication);

        return queryMapper.toTransactionDetailsResponseDto(transaction);
    }

    @Override
    public TransactionDetailsResponseDto searchByReferenceNo(String referenceNo, Authentication authentication) {

        technicalValidationService.validateReferenceNo(referenceNo);

        Transaction transaction = transactionRepository.findByReferenceNumber(referenceNo).orElseThrow(
                () -> new TransactionNotFoundException("Transaction Not Found with  referenceNo: " + referenceNo));

        assertCanView(transaction, authentication);

        return queryMapper.toTransactionDetailsResponseDto(transaction);
    }

    @Override
    public TransactionPageResponseDto<TransactionSummaryResponseDto> search(TransactionSearchRequestDto searchRequestDto, Pageable pageable, Authentication authentication) {
        validateSearchRequest(searchRequestDto);
        validateSort(pageable);
        Specification<Transaction> specification = buildSpecification(searchRequestDto,authentication);
        Page<Transaction> transactionPage = transactionRepository.findAll(specification, pageable);
        return queryMapper.toPageResponse(transactionPage);
    }

    private void assertCanView(Transaction transaction, Authentication authentication) {
        if (AuthenticationUtils.isAdmin(authentication)) {
            return;
        }

        String authenticatedUsername = authentication.getName();

        if (!isOwner(transaction.getSourceAccount(), authenticatedUsername)
                && !isOwner(transaction.getDestinationAccount(), authenticatedUsername)) {
            throw new AccessDeniedException("You are not authorized to access this transaction");
        }
    }

    private boolean isOwner(Account account, String username) {
        return account != null && username.equals(account.getCustomer().getUser().getUsername());
    }

    private Specification<Transaction> buildSpecification(TransactionSearchRequestDto searchRequestDto, Authentication authentication) {
        Specification<Transaction> specification;
        if (AuthenticationUtils.isAdmin(authentication)) {
            specification = (root, query, cb) -> cb.conjunction();
        } else {
            specification = TransactionSpecification.hasCustomerUsername(authentication.getName());
        }

        if (searchRequestDto.getAccountNumber() != null) {
            specification = specification.and(
                    TransactionSpecification.hasAccount(searchRequestDto.getAccountNumber()));
        }
        if (searchRequestDto.getCustomerId() != null) {
            specification = specification.and(
                    TransactionSpecification.hasCustomer(searchRequestDto.getCustomerId()));
        }
        if (searchRequestDto.getTransactionType() != null) {
            specification = specification.and(
                    TransactionSpecification.hasType(searchRequestDto.getTransactionType()));
        }
        if (searchRequestDto.getTransactionStatus() != null) {
            specification = specification.and(
                    TransactionSpecification.hasStatus(searchRequestDto.getTransactionStatus()));
        }
        if (searchRequestDto.getFromDate() != null) {
            specification = specification.and(
                    TransactionSpecification.createdFrom(searchRequestDto.getFromDate()));
        }
        if (searchRequestDto.getToDate() != null) {
            specification = specification.and(
                    TransactionSpecification.createdUntil(searchRequestDto.getToDate()));
        }
        if (searchRequestDto.getMinAmount() != null) {
            specification = specification.and(
                    TransactionSpecification.amountGreaterThanOrEqualTo(searchRequestDto.getMinAmount()));
        }
        if (searchRequestDto.getMaxAmount() != null) {
            specification = specification.and(
                    TransactionSpecification.amountLessThanOrEqualTo(searchRequestDto.getMaxAmount()));
        }

        return specification;
    }

    private void validateSearchRequest(
            TransactionSearchRequestDto request) {

        if (request.getFromDate() != null
                && request.getToDate() != null
                && request.getFromDate().isAfter(request.getToDate())) {
            throw new InvalidRequestException("fromDate cannot be after toDate");
        }

        if (request.getMinAmount() != null
                && request.getMaxAmount() != null
                && request.getMinAmount()
                .compareTo(request.getMaxAmount()) > 0) {
            throw new InvalidRequestException("minAmount cannot be greater than maxAmount");
        }

        if (request.getCustomerId() != null
                && request.getCustomerId() <= 0) {
            throw new InvalidRequestException("customerId must be greater than zero");
        }
    }

    private void validateSort(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new InvalidRequestException(
                        "Sorting by field '" + order.getProperty() + "' is not allowed");
            }
        });
    }

}
