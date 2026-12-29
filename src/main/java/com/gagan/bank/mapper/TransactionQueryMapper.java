package com.gagan.bank.mapper;

import com.gagan.bank.dto.TransactionDetailsResponseDto;
import com.gagan.bank.dto.TransactionPageResponseDto;
import com.gagan.bank.dto.TransactionSummaryResponseDto;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Transaction;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@NoArgsConstructor
@Component
public class TransactionQueryMapper {

    public TransactionPageResponseDto<TransactionSummaryResponseDto>
    toPageResponse(Page<Transaction> page) {

        TransactionPageResponseDto<TransactionSummaryResponseDto> response = new TransactionPageResponseDto<>();
        response.setContent(
                page.getContent()
                        .stream()
                        .map(this::toSummaryResponse)
                        .toList()
        );
        response.setPage(page.getNumber());
        response.setSize(page.getSize());
        response.setTotalElements(page.getTotalElements());
        response.setTotalPages(page.getTotalPages());
        response.setFirst(page.isFirst());
        response.setLast(page.isLast());

        return response;
    }


    private String getAccountNo(Account account){
        if(account == null || account.getAccountNumber().isEmpty()){
            return null;
        }
        return account.getAccountNumber();
    }

    private Long getOriginalTransactionId(Transaction transaction){
        if(transaction == null || transaction.getOriginalTransaction() == null ||transaction.getOriginalTransaction().getTransactionId() == null){
            return null;
        }
        return transaction.getOriginalTransaction().getTransactionId();
    }

    private String getOriginalReferenceNo(Transaction transaction){
        if(transaction == null || transaction.getOriginalTransaction() == null){
            return null;
        }
        return transaction.getOriginalTransaction().getReferenceNumber();
    }

    public TransactionDetailsResponseDto toTransactionDetailsResponseDto(Transaction transaction) {
        return TransactionDetailsResponseDto.builder()
                .transactionId(transaction.getTransactionId())
                .referenceNumber(transaction.getReferenceNumber())
                .transactionStatus(transaction.getTransactionStatus())
                .transactionType(transaction.getTransactionType())
                .amount(transaction.getAmount())
                .sourceAccountNumber(getAccountNo(transaction.getSourceAccount()))
                .destinationAccountNumber(getAccountNo(transaction.getDestinationAccount()))
                .originalTransactionId(getOriginalTransactionId(transaction))
                .originalTransactionReferenceNo(getOriginalReferenceNo(transaction))
                .channel(transaction.getChannel())
                .currency(transaction.getCurrency())
                .failureReason(transaction.getFailureReason())
                .remarks(transaction.getRemarks())
                .initiatedBy(transaction.getInitiatedBy())
                .completedAt(transaction.getCompletedAt())
                .createdAt(transaction.getCreatedAt())
                .build();
    }

    public TransactionSummaryResponseDto toSummaryResponse(Transaction transaction){
        return TransactionSummaryResponseDto.builder()
                .transactionId(transaction.getTransactionId())
                .referenceNumber(transaction.getReferenceNumber())
                .transactionStatus(transaction.getTransactionStatus())
                .transactionType(transaction.getTransactionType())
                .amount(transaction.getAmount())
                .sourceAccountNumber(getAccountNo(transaction.getSourceAccount()))
                .destinationAccountNumber(getAccountNo(transaction.getDestinationAccount()))
                .failureReason(transaction.getFailureReason())
                .channel(transaction.getChannel())
                .createdAt(transaction.getCreatedAt())
                .completedAt(transaction.getCompletedAt())
                .build();
    }
}
