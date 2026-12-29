package com.gagan.bank.concurrency;

import com.gagan.bank.enums.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.persistence.RollbackFailureHandler;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Reproduces the real failure mode: the request transaction loses an optimistic-lock race when it flushes at
 * COMMIT, i.e. outside any try/catch in the service. The PENDING row must end up FAILED, not stay PENDING.
 */
@SpringBootTest
@ActiveProfiles("test")
class RollbackFailureHandlerIntegrationTest {

    @Autowired
    private TransactionPersistenceService persistenceService;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate requestTransaction;
    private TransactionTemplate otherTransaction;

    private Long userId;
    private Long customerId;
    private Long accountId;

    @BeforeEach
    void setUp() {
        requestTransaction = new TransactionTemplate(transactionManager);
        otherTransaction = new TransactionTemplate(transactionManager);
        otherTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        String unique = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User user = userRepository.save(User.builder()
                .username("rb_" + unique)
                .password("not-used")
                .role(Role.ROLE_CUSTOMER)
                .build());
        Customer customer = customerRepository.save(Customer.builder()
                .firstName("Rollback")
                .lastName("Handler")
                .phone(String.valueOf(ThreadLocalRandom.current().nextLong(6_000_000_000L, 9_999_999_999L)))
                .email(unique + "@example.com")
                .user(user)
                .build());
        Account account = accountRepository.saveAndFlush(Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("1000.00"))
                .currency(Currency.INR)
                .accountNumber(String.valueOf(ThreadLocalRandom.current().nextLong(100_000_000_000L, 999_999_999_999L)))
                .customer(customer)
                .build());

        userId = user.getUserId();
        customerId = customer.getId();
        accountId = account.getAccountId();
    }

    @AfterEach
    void tearDown() {
        transactionRepository.deleteAllInBatch();
        accountRepository.deleteById(accountId);
        customerRepository.deleteById(customerId);
        userRepository.deleteById(userId);
    }

    private Transaction newDeposit() {
        Account account = accountRepository.findById(accountId).orElseThrow();
        return Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("100.00"))
                .transactionType(TransactionType.DEPOSIT)
                .currency(Currency.INR)
                .destinationAccount(account)
                .referenceNumber("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 17).toUpperCase())
                .channel(Channel.WEB)
                .build();
    }

    @Test
    void shouldMarkPendingTransactionFailedWhenCommitLosesAnOptimisticLockRace() {
        AtomicLong pendingId = new AtomicLong();
        Transaction deposit = newDeposit();

        assertThrows(OptimisticLockingFailureException.class, () -> requestTransaction.executeWithoutResult(status -> {
            Transaction pending = persistenceService.createPending(deposit);   // REQUIRES_NEW: committed immediately
            pendingId.set(pending.getTransactionId());
            RollbackFailureHandler.register(pending, persistenceService);

            Account account = accountRepository.findById(accountId).orElseThrow();
            account.setBalance(account.getBalance().add(new BigDecimal("100.00")));
            accountRepository.save(account);                                   // not flushed until commit

            // Another request updates the same account and commits first.
            otherTransaction.executeWithoutResult(other -> {
                Account same = accountRepository.findById(accountId).orElseThrow();
                same.setBalance(same.getBalance().add(BigDecimal.ONE));
                accountRepository.save(same);
            });
        }));

        Transaction persisted = transactionRepository.findById(pendingId.get()).orElseThrow();
        assertEquals(TransactionStatus.FAILED, persisted.getTransactionStatus());
        assertEquals(FailureReason.SYSTEM_ERROR, persisted.getFailureReason());
        assertNotNull(persisted.getCompletedAt());
        // only the other request's +1 was applied; the losing request's +100 was rolled back
        assertEquals(0, new BigDecimal("1001.00").compareTo(accountRepository.findById(accountId).orElseThrow().getBalance()));
    }

    @Test
    void shouldMarkPendingTransactionFailedWhenRequestTransactionRollsBack() {
        AtomicLong pendingId = new AtomicLong();
        Transaction deposit = newDeposit();

        assertThrows(IllegalStateException.class, () -> requestTransaction.executeWithoutResult(status -> {
            Transaction pending = persistenceService.createPending(deposit);
            pendingId.set(pending.getTransactionId());
            RollbackFailureHandler.register(pending, persistenceService);
            throw new IllegalStateException("boom");
        }));

        assertEquals(TransactionStatus.FAILED, transactionRepository.findById(pendingId.get()).orElseThrow().getTransactionStatus());
    }

    @Test
    void shouldLeaveSuccessfulTransactionUntouched() {
        AtomicLong pendingId = new AtomicLong();
        Transaction deposit = newDeposit();

        requestTransaction.executeWithoutResult(status -> {
            Transaction pending = persistenceService.createPending(deposit);
            pendingId.set(pending.getTransactionId());
            RollbackFailureHandler.register(pending, persistenceService);
            persistenceService.markSuccess(pending.getTransactionId());
        });

        assertEquals(TransactionStatus.SUCCESS, transactionRepository.findById(pendingId.get()).orElseThrow().getTransactionStatus());
    }

    @Test
    void shouldNotOverwriteATransactionThatWasAlreadyMarkedFailed() {
        Transaction pending = persistenceService.createPending(newDeposit());
        persistenceService.markFailed(pending.getTransactionId(), new IllegalArgumentException("original reason"));

        assertFalse(persistenceService.markFailedIfPending(pending.getTransactionId(), FailureReason.SYSTEM_ERROR));

        assertEquals(FailureReason.UNKNOWN, transactionRepository.findById(pending.getTransactionId()).orElseThrow().getFailureReason());
    }
}
