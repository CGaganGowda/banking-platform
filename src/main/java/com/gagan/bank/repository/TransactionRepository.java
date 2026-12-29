package com.gagan.bank.repository;

import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {
    Optional<Transaction> findByReferenceNumber(String referenceNumber);

    boolean existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(
            Transaction originalTransaction,
            TransactionType transactionType,
            TransactionStatus transactionStatus
    );

    boolean existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(
            Transaction originalTransaction,
            Collection<TransactionType> transactionTypes,
            Collection<TransactionStatus> transactionStatuses
    );

    List<Transaction> findByTransactionStatusAndCreatedAtBefore(
            TransactionStatus transactionStatus,
            LocalDateTime cutoff
    );

    /**
     * Fetches the to-one associations used by the summary mapper in the same query,
     * avoiding one extra query per row (N+1) when a page of transactions is rendered.
     */
    @Override
    @EntityGraph(attributePaths = {"sourceAccount", "destinationAccount", "originalTransaction"})
    Page<Transaction> findAll(Specification<Transaction> specification, Pageable pageable);
}
