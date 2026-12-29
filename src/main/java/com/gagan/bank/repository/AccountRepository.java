package com.gagan.bank.repository;

import com.gagan.bank.enums.AccountType;
import com.gagan.bank.model.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    int countByCustomer_IdAndAccountType(long customerId, AccountType accountType);
    int countByCustomer_Id(long customerId);
    Optional<Account> findByAccountNumber(String accountNumber);
    boolean existsByAccountNumber(String accountNumber);
    Page<Account> findByCustomer_Id(long customerId, Pageable pageable);
}
