package com.gagan.bank.persistence;

import com.gagan.bank.enums.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest
public class TransactionPersistenceServiceIntegrationTest {

    @Autowired
    private TransactionPersistenceService transactionPersistenceService;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    private TransactionTemplate transactionTemplate;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp(){
        transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Test
    void shouldLoadPersistenceServiceAndRepository(){
        assertNotNull(transactionPersistenceService);
        assertNotNull(transactionRepository);
    }

    @Test
    void shouldPersistPendingTransactionToDatabase(){
        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20260902ABC12345")
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);

        assertNotNull(savedTransaction.getTransactionId());
        assertEquals(TransactionStatus.PENDING, savedTransaction.getTransactionStatus());

        Transaction persistedTransaction = transactionRepository.findById(savedTransaction.getTransactionId()).orElseThrow();
        assertEquals(new BigDecimal("1000.00"), persistedTransaction.getAmount());
        assertEquals("TXN20260902ABC12345", persistedTransaction.getReferenceNumber());
    }
    @Test
    void shouldClearFailureReasonAndCompletedAtWhenCreatingPendingTransaction() {
        String referenceNo = "TXN20260903XYZ12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .transactionStatus(TransactionStatus.FAILED)
                .failureReason(FailureReason.UNKNOWN)
                .currency(Currency.INR)
                .completedAt(LocalDateTime.now().minusMinutes(5))
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);

        assertNotNull(savedTransaction.getTransactionId());
        assertEquals(TransactionStatus.PENDING, savedTransaction.getTransactionStatus());
        assertNull(savedTransaction.getFailureReason());
        assertNull(savedTransaction.getCompletedAt());

        Transaction persistedTransaction = transactionRepository.findById(savedTransaction.getTransactionId()).orElseThrow();
        assertEquals(TransactionStatus.PENDING, persistedTransaction.getTransactionStatus());
        assertNull(savedTransaction.getFailureReason());
        assertNull(savedTransaction.getCompletedAt());
    }
    @Test
    void shouldCommitMarkFailedEvenWhenOuterTransactionRollsBack(){
        String referenceNo = "TXN20260903BCD12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
        Long transactionId = savedTransaction.getTransactionId();

        assertThrows(RuntimeException.class,()-> transactionTemplate.executeWithoutResult(transactionStatus -> {
            transactionPersistenceService.markFailed(transactionId, new RuntimeException("Simulated Failure"));
            throw new RuntimeException("Force Outer transaction Roll back");
        }));

        Transaction persistedTransaction = transactionRepository.findById(savedTransaction.getTransactionId()).orElseThrow();
        assertNotNull(persistedTransaction.getCompletedAt());
    }
    @Test
    void shouldRollBackMarkSuccessWhenOuterTransactionRollsBack(){
        String referenceNo = "TXN20260903CDE12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
        Long transactionId = savedTransaction.getTransactionId();

        assertThrows(RuntimeException.class,()-> transactionTemplate.executeWithoutResult(transactionStatus -> {
            transactionPersistenceService.markSuccess(transactionId);
            throw new RuntimeException("Force outer transaction roll back");
        }));

        Transaction persistedTransaction = transactionRepository.findById(savedTransaction.getTransactionId()).orElseThrow();
        assertEquals(TransactionStatus.PENDING, persistedTransaction.getTransactionStatus());
    }
    @Test
    void shouldCommitCreatePendingEvenWhenOuterTransactionRollsBack(){

        AtomicLong transactionId = new AtomicLong();

        assertThrows(RuntimeException.class,()-> transactionTemplate.executeWithoutResult(transactionStatus -> {
            Transaction transaction = Transaction.builder()
                    .referenceNumber("TXN20260903DEF12345")
                    .currency(Currency.INR)
                    .transactionType(TransactionType.DEPOSIT)
                    .amount(new BigDecimal("1000"))
                    .initiatedBy(InitiatedBy.ADMIN)
                    .channel(Channel.ATM)
                    .build();

            Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
            transactionId.set(savedTransaction.getTransactionId());
            throw new RuntimeException("Force Outer transaction Roll back");
        }));

        Transaction persistedTransaction = transactionRepository.findById(transactionId.get()).orElseThrow();
        assertEquals(TransactionStatus.PENDING, persistedTransaction.getTransactionStatus());
        assertEquals(new BigDecimal("1000.00"), persistedTransaction.getAmount());
    }
    @Test
    void shouldRollbackMarkCompensationSuccessWhenOuterTransactionRollsBack(){
        String referenceNo = "TXN20260903EFG12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
        Long transactionId = savedTransaction.getTransactionId();

        assertThrows(RuntimeException.class,()-> transactionTemplate.executeWithoutResult(transactionStatus -> {
            transactionPersistenceService.markCompensationSuccess(transactionId);
            throw new RuntimeException("Force outer transaction roll back");
        }));

        Transaction persistedTransaction = transactionRepository.findById(savedTransaction.getTransactionId()).orElseThrow();
        assertEquals(TransactionStatus.PENDING, persistedTransaction.getTransactionStatus());
    }
    @Test
    void shouldPersistMarkSuccessUsingDirtyChecking(){
        String referenceNo = "TXN2026090FGH12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction =  transactionPersistenceService.createPending(transaction);
        Long transactionId = savedTransaction.getTransactionId();

        transactionTemplate.executeWithoutResult(transactionStatus -> {
            Transaction updatedTransaction = transactionPersistenceService.markSuccess(savedTransaction.getTransactionId());
            assertEquals(TransactionStatus.SUCCESS, updatedTransaction.getTransactionStatus());
            assertNotNull(updatedTransaction.getCompletedAt());
        });

        Transaction persistedTransaction = transactionRepository.findById(transactionId).orElseThrow();

        assertEquals(TransactionStatus.SUCCESS, persistedTransaction.getTransactionStatus());
        assertNotNull(persistedTransaction.getCompletedAt());
    }
    @Test
    void shouldPersistMarkCompensationSuccessUsingDirtyChecking(){
        String referenceNo = "TXN20260903ABC12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.REFUND)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
        Long transactionId = savedTransaction.getTransactionId();

        transactionTemplate.executeWithoutResult(transactionStatus -> {
            Transaction updatedTransaction = transactionPersistenceService.markCompensationSuccess(savedTransaction.getTransactionId());
            assertEquals(TransactionStatus.SUCCESS, updatedTransaction.getTransactionStatus());
            assertNotNull(updatedTransaction.getCompletedAt());
        });

        Transaction persistedTransaction = transactionRepository.findById(transactionId).orElseThrow();

        assertEquals(TransactionStatus.SUCCESS, persistedTransaction.getTransactionStatus());
        assertNotNull(persistedTransaction.getCompletedAt());
    }
    @Test
    void shouldPersistUpdateAccountAssociationUsingDirtyChecking(){

        User user = User.builder()
                .username("Test")
                .password("Test")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Integration")
                .lastName("Test")
                .phone("9900234888")
                .email("test#123@hotmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account sourceAccount = Account.builder()
                .currency(Currency.INR)
                .balance(new BigDecimal("1000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("ACC001")
                .customer(savedCustomer)
                .build();
        Account destinationAccount = Account.builder()
                .currency(Currency.INR)
                .balance(new BigDecimal("3000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("ACC002")
                .customer(savedCustomer)
                .build();

        sourceAccount = accountRepository.save(sourceAccount);
        destinationAccount = accountRepository.save(destinationAccount);

        final Account savedSourceAccount = sourceAccount;
        final Account savedDestinationAccount = destinationAccount;

        String referenceNo = "TXN20260904ABC12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.TRANSFER)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
        Long transactionId =  savedTransaction.getTransactionId();

        transactionTemplate.executeWithoutResult(transactionStatus -> transactionPersistenceService.updateAccountAssociation(transactionId,savedSourceAccount,savedDestinationAccount));

        Transaction persistedTransaction = transactionRepository.findById(transactionId).orElseThrow();
        assertNotNull(persistedTransaction.getSourceAccount());
        assertNotNull(persistedTransaction.getDestinationAccount());

        assertEquals(sourceAccount.getAccountId(), persistedTransaction.getSourceAccount().getAccountId());

        assertEquals(destinationAccount.getAccountId(), persistedTransaction.getDestinationAccount().getAccountId());
    }
    @Test
    void shouldRollBackAccountAssociationWhenOuterTransactionRollsBack(){
        User user = User.builder()
                .username("Roll Back")
                .password("Test")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Integration")
                .lastName("Test")
                .phone("9900134888")
                .email("test@hotmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account sourceAccount = Account.builder()
                .currency(Currency.INR)
                .balance(new BigDecimal("1000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("ACC099")
                .customer(savedCustomer)
                .build();
        Account destinationAccount = Account.builder()
                .currency(Currency.INR)
                .balance(new BigDecimal("3000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("ACC098")
                .customer(savedCustomer)
                .build();

        sourceAccount = accountRepository.save(sourceAccount);
        destinationAccount = accountRepository.save(destinationAccount);

        final Account savedSourceAccount = sourceAccount;
        final Account savedDestinationAccount = destinationAccount;

        String referenceNo = "TXN20260904DEF12345";
        Transaction transaction = Transaction.builder()
                .referenceNumber(referenceNo)
                .currency(Currency.INR)
                .transactionType(TransactionType.TRANSFER)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.ADMIN)
                .channel(Channel.ATM)
                .build();

        Transaction savedTransaction = transactionPersistenceService.createPending(transaction);
        Long transactionId =  savedTransaction.getTransactionId();

        assertThrows(RuntimeException.class,()-> transactionTemplate.executeWithoutResult(transactionStatus -> {
            transactionPersistenceService.updateAccountAssociation(transactionId,savedSourceAccount,savedDestinationAccount);
            throw new RuntimeException("Force outer transaction roll back");
        }));

        Transaction persistedTransaction = transactionRepository.findById(savedTransaction.getTransactionId()).orElseThrow();
        assertEquals(TransactionStatus.PENDING, persistedTransaction.getTransactionStatus());
        assertNull(persistedTransaction.getSourceAccount());
        assertNull(persistedTransaction.getDestinationAccount());
    }



    @Test
    void shouldPersistAccountWithInitialVersion(){
        User user = User.builder()
                .username("initial")
                .password("Version")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Atomic")
                .lastName("Integrate")
                .phone("9900134121")
                .email("atom@hotmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountNumber("ACC079")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("10000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        Account savedAccount = accountRepository.save(account);

        assertNotNull(savedAccount.getAccountId());
        assertEquals(0L, savedAccount.getVersion());
    }
    @Test
    void shouldLoadSameAccountVersionInTwoSeparateTransactions(){
        User user = User.builder()
                .username("Atomicity")
                .password("atomTest")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Atomicity")
                .lastName("Integration")
                .phone("9900134111")
                .email("automixity@hotmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountNumber("ACC097")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        Account savedAccount = accountRepository.save(account);

        Long accountId = savedAccount.getAccountId();

        Account accountA = transactionTemplate.execute(transactionStatus -> accountRepository.findById(accountId).orElseThrow());
        Account accountB = transactionTemplate.execute(transactionStatus -> accountRepository.findById(accountId).orElseThrow());

        assertNotNull(accountA);
        assertNotNull(accountB);
        assertEquals(accountA.getAccountNumber(), accountB.getAccountNumber());
        assertEquals(accountA.getVersion(), accountB.getVersion());
        assertEquals(new BigDecimal("1000.00"), accountB.getBalance());
        assertEquals(new BigDecimal("1000.00"), accountA.getBalance());
    }
    @Test
    void shouldThrowOptimisticLockExceptionWhenUpdatingStaleAccount(){
        User user = User.builder()
                .username("Optimistic Lock")
                .password("optimistic")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Optimistic")
                .lastName("Lock")
                .phone("9900156111")
                .email("optimistic@hotmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountNumber("ACC094")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("2000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        Account savedAccount = accountRepository.save(account);

        Long accountId = savedAccount.getAccountId();

        Account accountA = transactionTemplate.execute(transactionStatus -> accountRepository.findById(accountId).orElseThrow());
        Account accountB = transactionTemplate.execute(transactionStatus -> accountRepository.findById(accountId).orElseThrow());

        assertNotNull(accountA);
        assertNotNull(accountB);

        transactionTemplate.executeWithoutResult(status -> {
            Account currentAccount = accountRepository.findById(accountId).orElseThrow();
            currentAccount.setBalance(new BigDecimal("1100.00"));
        });

        assertThrows(OptimisticLockingFailureException.class, () -> transactionTemplate.executeWithoutResult(status -> {
                    accountB.setBalance(new BigDecimal("1200.00"));
                    accountRepository.save(accountB);
                }));
    }
    @Test
    void shouldPreserveWinningUpdateWhenStaleAccountUpdateFails(){
        User user = User.builder()
                .username("Lost Update")
                .password("LostTest")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Lost")
                .lastName("Update")
                .phone("9900156231")
                .email("lost@updatte.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountNumber("ACC089")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("3000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        Account savedAccount = accountRepository.save(account);

        Long accountId = savedAccount.getAccountId();

        Account accountA = transactionTemplate.execute(transactionStatus -> accountRepository.findById(accountId).orElseThrow());
        Account accountB = transactionTemplate.execute(transactionStatus -> accountRepository.findById(accountId).orElseThrow());

        assertNotNull(accountA);
        assertNotNull(accountB);

        transactionTemplate.executeWithoutResult(status -> {
           Account currentAccount = accountRepository.findById(accountId).orElseThrow();
           currentAccount.setBalance(new BigDecimal("1100.00"));
        });
        assertThrows(OptimisticLockingFailureException.class, () -> transactionTemplate.executeWithoutResult(status -> {
            accountB.setBalance(new BigDecimal("1200.00"));
            accountRepository.save(accountB);
        }));

        Account finalAccount = accountRepository.findById(accountId).orElseThrow();

        assertEquals(new BigDecimal("1100.00"), finalAccount.getBalance());
        assertEquals(1L,  finalAccount.getVersion());
    }

    @Test
    void shouldMarkStalePendingTransactionAsFailed() {
        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20261026PEND0001")
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("1000.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .build();

        Transaction saved = transactionPersistenceService.createPending(transaction);
        LocalDateTime cutoff = LocalDateTime.now().plusMinutes(1);

        transactionPersistenceService.markStalePendingFailed(saved.getTransactionId(), cutoff);

        Transaction persisted = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        assertEquals(TransactionStatus.FAILED, persisted.getTransactionStatus());
        assertEquals(FailureReason.SYSTEM_ERROR, persisted.getFailureReason());
        assertNotNull(persisted.getCompletedAt());
    }

    @Test
    void shouldLeaveRecentPendingTransactionUnchanged() {
        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20261026PEND0002")
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("1000.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .build();

        Transaction saved = transactionPersistenceService.createPending(transaction);
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(1);

        transactionPersistenceService.markStalePendingFailed(saved.getTransactionId(), cutoff);

        Transaction persisted = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        assertEquals(TransactionStatus.PENDING, persisted.getTransactionStatus());
        assertNull(persisted.getFailureReason());
        assertNull(persisted.getCompletedAt());
    }

    @Test
    void shouldMarkStalePendingTransactionAsFailedEvenWhenSourceAccountIsLinked() {
        User user = userRepository.save(User.builder()
                .username("stale-guard-user")
                .password("Test")
                .role(Role.ROLE_ADMIN)
                .build());

        Customer customer = customerRepository.save(Customer.builder()
                .firstName("Integration")
                .lastName("Guard")
                .phone("9900234891")
                .email("stale.guard@example.com")
                .user(user)
                .build());

        Account account = accountRepository.save(Account.builder()
                .currency(Currency.INR)
                .balance(new BigDecimal("1000.00"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("987654321012")
                .customer(customer)
                .build());

        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20261026PEND0003")
                .transactionType(TransactionType.WITHDRAWAL)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .sourceAccount(account)
                .build();

        Transaction saved = transactionPersistenceService.createPending(transaction);

        transactionPersistenceService.markStalePendingFailed(saved.getTransactionId(), LocalDateTime.now().plusMinutes(1));

        Transaction persisted = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        assertEquals(TransactionStatus.FAILED, persisted.getTransactionStatus());
        assertEquals(FailureReason.SYSTEM_ERROR, persisted.getFailureReason());
        assertNotNull(persisted.getCompletedAt());
        assertNotNull(persisted.getSourceAccount());
        assertEquals(account.getAccountId(), persisted.getSourceAccount().getAccountId());
    }

    @Test
    void shouldMarkStalePendingTransactionAsFailedEvenWhenDestinationAccountIsLinked() {
        User user = userRepository.save(User.builder()
                .username("stale-destination-user")
                .password("Test")
                .role(Role.ROLE_ADMIN)
                .build());

        Customer customer = customerRepository.save(Customer.builder()
                .firstName("Integration")
                .lastName("DestinationGuard")
                .phone("9900234892")
                .email("stale.destination@example.com")
                .user(user)
                .build());

        Account account = accountRepository.save(Account.builder()
                .currency(Currency.INR)
                .balance(new BigDecimal("1000.00"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("987654321013")
                .customer(customer)
                .build());

        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20261026PEND0004")
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.PENDING)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .destinationAccount(account)
                .build();

        Transaction saved = transactionPersistenceService.createPending(transaction);

        transactionPersistenceService.markStalePendingFailed(saved.getTransactionId(), LocalDateTime.now().plusMinutes(1));

        Transaction persisted = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        assertEquals(TransactionStatus.FAILED, persisted.getTransactionStatus());
        assertEquals(FailureReason.SYSTEM_ERROR, persisted.getFailureReason());
        assertNotNull(persisted.getCompletedAt());
        assertNotNull(persisted.getDestinationAccount());
        assertEquals(account.getAccountId(), persisted.getDestinationAccount().getAccountId());
    }


    @Test
    void shouldLeaveSuccessfulTransactionUnchangedDuringStaleRecovery() {
        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20261026PEND0005")
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .build();

        Transaction saved = transactionRepository.saveAndFlush(transaction);

        transactionPersistenceService.markStalePendingFailed(saved.getTransactionId(), LocalDateTime.now().plusMinutes(1));

        Transaction persisted = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        assertEquals(TransactionStatus.SUCCESS, persisted.getTransactionStatus());
        assertNull(persisted.getFailureReason());
        assertNotNull(persisted.getCompletedAt());
    }


    @Test
    void shouldLeaveFailedTransactionUnchangedDuringStaleRecovery() {
        LocalDateTime completedAt = LocalDateTime.now().minusMinutes(10);

        Transaction transaction = Transaction.builder()
                .referenceNumber("TXN20261026PEND0006")
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.FAILED)
                .failureReason(FailureReason.INVALID_AMOUNT)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.INR)
                .channel(Channel.WEB)
                .initiatedBy(InitiatedBy.ADMIN)
                .completedAt(completedAt)
                .build();

        Transaction saved = transactionRepository.saveAndFlush(transaction);

        Transaction beforeRecovery = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        transactionPersistenceService.markStalePendingFailed(saved.getTransactionId(), LocalDateTime.now().plusMinutes(1));

        Transaction persisted = transactionRepository.findById(saved.getTransactionId()).orElseThrow();

        assertEquals(TransactionStatus.FAILED, persisted.getTransactionStatus());
        assertEquals(beforeRecovery.getFailureReason(), persisted.getFailureReason());
        assertEquals(beforeRecovery.getCompletedAt(), persisted.getCompletedAt());
    }


}
