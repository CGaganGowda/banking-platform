package com.gagan.bank.repository;

import com.gagan.bank.enums.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.specification.TransactionSpecification;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@Transactional
@ActiveProfiles("test")
@SpringBootTest
public class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void cleanUp() {
        transactionRepository.deleteAllInBatch();
    }

    @Test
    void shouldFindTransactionByReferenceNumber(){
        Transaction transaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260709ABC12345")
                .channel(Channel.ATM)
                .remarks("Find By Reference Test")
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        Optional<Transaction> foundTransaction = transactionRepository.findByReferenceNumber(savedTransaction.getReferenceNumber());

        assertTrue(foundTransaction.isPresent());
        assertEquals(foundTransaction.get().getReferenceNumber(), savedTransaction.getReferenceNumber());
        assertEquals(foundTransaction.get().getAmount(), savedTransaction.getAmount());
    }
    @Test
    void shouldReturnEmptyWhenTransactionDoesNotExist(){
        Optional<Transaction> persistedTxn = transactionRepository.findByReferenceNumber("TXN20260709ABC23456");

        assertTrue(persistedTxn.isEmpty());
    }
    @Test
    void shouldReturnTrueWhenMatchingCompensationTransactionExists(){
        Transaction originalTransaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260709ABC09876")
                .channel(Channel.WEB)
                .remarks("Duplicate TXN Test")
                .build();

        originalTransaction = transactionRepository.save(originalTransaction);

        Transaction refundedTransaction = Transaction.builder()
                .initiatedBy(InitiatedBy.SYSTEM)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.REFUND)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .originalTransaction(originalTransaction)
                .referenceNumber("TXN20260709ABC091236")
                .channel(Channel.WEB)
                .remarks("Duplicate TXN Test")
                .build();
        transactionRepository.save(refundedTransaction);

        boolean exists = transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(originalTransaction,TransactionType.REFUND,TransactionStatus.SUCCESS);

        assertTrue(exists);
    }
    @Test
    void shouldReturnFalseWhenMatchingCompensationTransactionDoesNotExist(){
        Transaction originalTransaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("2000.00"))
                .transactionType(TransactionType.WITHDRAWAL)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260709ABC06571")
                .channel(Channel.WEB)
                .remarks("Duplicate TXN Test")
                .build();

        originalTransaction = transactionRepository.save(originalTransaction);

        boolean exists = transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(originalTransaction,TransactionType.REVERSAL, TransactionStatus.SUCCESS);

        assertFalse(exists);
    }
    @Test
    void shouldReturnFalseWhenCompensationTransactionTypeDoesNotMatch(){
        Transaction originalTransaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1500.00"))
                .transactionType(TransactionType.WITHDRAWAL)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260709ORIGIN09876")
                .channel(Channel.WEB)
                .remarks("Duplicate TXN Test with wrong transaction type")
                .build();
        originalTransaction = transactionRepository.save(originalTransaction);

        Transaction compensationTransaction = Transaction.builder()
                .originalTransaction(originalTransaction)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.REVERSAL)
                .amount(new BigDecimal("1500.00"))
                .referenceNumber("TXN20260907QWERTY4637")
                .channel(Channel.BRANCH)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.SCHEDULER)
                .completedAt(LocalDateTime.now().minusMinutes(4))
                .remarks("Wrong Transaction type test")
                .build();
        transactionRepository.save(compensationTransaction);

        boolean exists = transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(originalTransaction,TransactionType.REFUND, TransactionStatus.SUCCESS);
        assertFalse(exists);
    }
    @Test
    void shouldReturnFalseWhenCompensationTransactionStatusDoesNotMatch(){
        Transaction originalTransaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1500.00"))
                .transactionType(TransactionType.WITHDRAWAL)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260709TEST109876")
                .channel(Channel.WEB)
                .remarks("Duplicate TXN Test with wrong transaction type")
                .build();
        originalTransaction = transactionRepository.save(originalTransaction);

        Transaction compensationTransaction = Transaction.builder()
                .originalTransaction(originalTransaction)
                .transactionStatus(TransactionStatus.PENDING)
                .transactionStatus(TransactionStatus.PENDING)
                .transactionType(TransactionType.REVERSAL)
                .amount(new BigDecimal("1500.00"))
                .referenceNumber("TXN20260907LKJHG4637")
                .channel(Channel.BRANCH)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.SCHEDULER)
                .completedAt(LocalDateTime.now().minusMinutes(4))
                .remarks("Wrong Transaction type test")
                .build();
        transactionRepository.save(compensationTransaction);

        boolean exists = transactionRepository.existsByOriginalTransactionAndTransactionTypeAndTransactionStatus(originalTransaction,TransactionType.REFUND, TransactionStatus.SUCCESS);
        assertFalse(exists);
    }

    @Test
    void shouldReturnAllTransactionsWhenNoFiltersApplied(){
        Transaction transaction1 = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20261430ABCDE12345")
                .channel(Channel.ATM)
                .remarks("Specification Test")
                .build();

        Transaction transaction2 = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("10000.00"))
                .transactionType(TransactionType.WITHDRAWAL)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20261431POIUY0987")
                .channel(Channel.ATM)
                .remarks("Find By Reference Test")
                .build();

        transactionRepository.save(transaction1);
        transactionRepository.save(transaction2);
        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = (root,query, cb) -> cb.conjunction();

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result).isNotEmpty();
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent())
                .extracting(Transaction::getReferenceNumber)
                .containsExactlyInAnyOrder("TXN20261430ABCDE12345","TXN20261431POIUY0987");
    }
    @Test
    void shouldReturnOnlyTransactionsOfRequestedTransactionType(){
        Transaction transaction1 = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("2500.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20261500MNVBF12345")
                .channel(Channel.ATM)
                .remarks("Specification Transaction Type Test")
                .build();

        Transaction transaction2 = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("4000.00"))
                .transactionType(TransactionType.REFUND)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20261501AMBVP7843")
                .channel(Channel.ATM)
                .remarks("Specification Transaction Type Test")
                .build();

        transactionRepository.save(transaction1);
        transactionRepository.save(transaction2);
        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.hasType(TransactionType.DEPOSIT);

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result).isNotEmpty();
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().getFirst().getReferenceNumber()).isEqualTo("TXN20261500MNVBF12345");
        assertThat(result.getContent().getFirst().getTransactionType()).isEqualTo(TransactionType.DEPOSIT);
    }
    @Test
    void shouldReturnOnlyTransactionsOfRequestedTransactionStatus(){
        Transaction transaction1 = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("3500.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.PENDING)
                .currency(Currency.INR)
                .referenceNumber("TXN20261507POIU0987")
                .channel(Channel.ATM)
                .remarks("Specification Transaction Status Test")
                .build();

        Transaction transaction2 = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("5600.00"))
                .transactionType(TransactionType.REVERSAL)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20261508LKJIO567")
                .channel(Channel.ATM)
                .remarks("Find By Reference Test")
                .build();

        transactionRepository.save(transaction1);
        transactionRepository.save(transaction2);
        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.hasStatus(TransactionStatus.PENDING);

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result).isNotEmpty();
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().getFirst().getTransactionStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(result.getContent().getFirst().getReferenceNumber()).isEqualTo("TXN20261507POIU0987");
    }
    @Test
    void shouldReturnTransactionsWhereAccountIsSourceOrDestination(){

        User user = User.builder()
                .username("specification")
                .password("account")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Specific")
                .lastName("source")
                .phone("9840776231")
                .email("specification@yahoo.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);


        Account sourceAccount = Account.builder()
                .accountNumber("ACC000000001")
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000.00"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(sourceAccount);

        Account destinationAccount = Account.builder()
                .accountNumber("ACC000000002")
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000.00"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(destinationAccount);

        Transaction transaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.TRANSFER)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260907SPEC0031")
                .channel(Channel.WEB)
                .sourceAccount(sourceAccount)
                .destinationAccount(destinationAccount)
                .remarks("Account Specification Test")
                .build();

        transactionRepository.save(transaction);
        Specification<Transaction> specification = TransactionSpecification.hasAccount(sourceAccount.getAccountNumber());

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result).isNotEmpty();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getSourceAccount().getAccountNumber()).isEqualTo("ACC000000001");

        Specification<Transaction> specification1 = TransactionSpecification.hasAccount(destinationAccount.getAccountNumber());

        Page<Transaction> result1 = transactionRepository.findAll(specification1, PageRequest.of(0, 10));

        assertThat(result1).isNotEmpty();
        assertThat(result1.getContent()).hasSize(1);
        assertThat(result1.getContent().getFirst().getDestinationAccount().getAccountNumber()).isEqualTo("ACC000000002");
    }
    @Test
    void shouldReturnTransactionsWhereCustomerOwnsSourceOrDestinationAccount(){
        User user = User.builder()
                .username("has")
                .password("customer")
                .role(Role.ROLE_ADMIN)
                .build();
        User user1 = User.builder()
                .role(Role.ROLE_CUSTOMER)
                .username("user_1")
                .password("date")
                .build();

        User savedUser = userRepository.save(user);
        User savedUser1 = userRepository.save(user1);

        Customer customer = Customer.builder()
                .firstName("destination")
                .lastName("custom")
                .phone("9840726231")
                .email("custom@apple.com")
                .user(savedUser)
                .build();
        Customer customer1 = Customer.builder()
                .firstName("Intelli")
                .lastName("idea")
                .phone("7316088941")
                .email("intellij.idea@hostshot.com")
                .user(savedUser1)
                .build();
        Customer savedCustomer = customerRepository.save(customer);
        Customer savedCustomer1 = customerRepository.save(customer1);


        Account sourceAccount = Account.builder()
                .accountNumber("ACC000000011")
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000.00"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(sourceAccount);

        Account destinationAccount = Account.builder()
                .accountNumber("ACC000000012")
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("5000.00"))
                .currency(Currency.INR)
                .customer(savedCustomer1)
                .build();
        accountRepository.save(destinationAccount);

        Transaction transaction = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.TRANSFER)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20260907SPEC0032")
                .channel(Channel.WEB)
                .sourceAccount(sourceAccount)
                .destinationAccount(destinationAccount)
                .remarks("Account Specification Test")
                .build();
        transactionRepository.save(transaction);

        Specification<Transaction> specification = TransactionSpecification.hasCustomer(savedCustomer.getId());

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result).isNotEmpty();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getSourceAccount().getCustomer().getId()).isEqualTo(savedCustomer.getId());

        Specification<Transaction> specification1 = TransactionSpecification.hasCustomer(savedCustomer1.getId());

        Page<Transaction> result1 = transactionRepository.findAll(specification1, PageRequest.of(0, 10));

        assertThat(result1).isNotEmpty();
        assertThat(result1.getContent()).hasSize(1);
        assertThat(result1.getContent().getFirst().getDestinationAccount().getCustomer().getId()).isEqualTo(savedCustomer1.getId());
    }
    @Test
    void shouldReturnTransactionsCreatedFromGivenDateTime(){
        User user = User.builder()
                .username("greater")
                .password("time")
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("lesser")
                .lastName("than")
                .phone("1234567890")
                .email("equal.to@clear.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .customer(savedCustomer)
                .currency(Currency.INR)
                .balance(new BigDecimal("1000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST0001")
                .build();
        Account savedAccount = accountRepository.save(account);

        Transaction before = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20261916LKJHP6789")
                .amount(new BigDecimal("1999"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        Transaction exactlyAtBoundary = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.WITHDRAWAL)
                .referenceNumber("TXN20261919ZXCVB5432")
                .amount(new BigDecimal("2500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .sourceAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        Transaction after = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20261920JHGFD32765")
                .amount(new BigDecimal("1000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        transactionRepository.save(before);
        transactionRepository.save(after);
        transactionRepository.save(exactlyAtBoundary);
        transactionRepository.flush();

        LocalDateTime from = LocalDateTime.of(2026,1,10,10,0);

        entityManager.createNativeQuery("""
                    UPDATE transactions
                    SET created_at = ?1
                    WHERE transaction_id = ?2
        """)
                .setParameter(1, LocalDateTime.of(2026, 1, 10, 9, 59))
                .setParameter(2, before.getTransactionId())
                .executeUpdate();

        entityManager.createNativeQuery("""
                    UPDATE transactions
                    SET created_at = ?1
                    WHERE transaction_id = ?2
        """)
                .setParameter(1, from)
                .setParameter(2, exactlyAtBoundary.getTransactionId())
                .executeUpdate();

        entityManager.createNativeQuery("""
                    UPDATE transactions
                    SET created_at = ?1
                    WHERE transaction_id = ?2
        """)
                .setParameter(1, LocalDateTime.of(2026, 1, 10, 10, 1))
                .setParameter(2, after.getTransactionId())
                .executeUpdate();

        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.createdFrom(from);
        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Transaction::getReferenceNumber)
                .containsExactlyInAnyOrder("TXN20261919ZXCVB5432","TXN20261920JHGFD32765");
    }
    @Test
    void shouldReturnTransactionsCreatedUntilGivenDateTime(){
        User user = User.builder()
                .username("until")
                .password("now")
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("until")
                .lastName("now")
                .phone("0987654321")
                .email("until@now.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .customer(savedCustomer)
                .currency(Currency.INR)
                .balance(new BigDecimal("5000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST0002")
                .build();
        Account savedAccount = accountRepository.save(account);

        Transaction before = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20262004UYTR876")
                .amount(new BigDecimal("1000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        LocalDateTime until =
                LocalDateTime.of(2026, 1, 10, 10, 0);

        Transaction exactlyAtBoundary = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.WITHDRAWAL)
                .referenceNumber("TXN20262005REWQ4567")
                .amount(new BigDecimal("2000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .sourceAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        Transaction after = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20262006YTRE6543")
                .amount(new BigDecimal("3000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        transactionRepository.save(before);
        transactionRepository.save(exactlyAtBoundary);
        transactionRepository.save(after);

        transactionRepository.flush();

        entityManager.createNativeQuery("""
            UPDATE transactions
            SET created_at = :createdAt
            WHERE transaction_id = :id
            """).setParameter("createdAt",
                        LocalDateTime.of(2026, 1, 10, 9, 59))
                .setParameter("id", before.getTransactionId())
                .executeUpdate();

        entityManager.createNativeQuery("""
            UPDATE transactions
            SET created_at = :createdAt
            WHERE transaction_id = :id
            """).setParameter("createdAt", until)
                .setParameter("id", exactlyAtBoundary.getTransactionId())
                .executeUpdate();

        entityManager.createNativeQuery("""
            UPDATE transactions
            SET created_at = :createdAt
            WHERE transaction_id = :id
            """).setParameter("createdAt", LocalDateTime.of(2026, 1, 10, 10, 1))
                .setParameter("id", after.getTransactionId())
                .executeUpdate();

        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.createdUntil(until);

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Transaction::getReferenceNumber)
                .containsExactlyInAnyOrder("TXN20262004UYTR876", "TXN20262005REWQ4567");
    }

    @Test
    void shouldReturnTransactionsWithAmountGreaterThanOrEqualToMinimumAmount(){
        User user = User.builder()
                .username("amount")
                .password("to")
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("than")
                .lastName("mini")
                .phone("25863493731")
                .email("mini@than.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .customer(savedCustomer)
                .currency(Currency.INR)
                .balance(new BigDecimal("5000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST0003")
                .build();
        Account savedAccount = accountRepository.save(account);

        Transaction transaction1 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20260940UYTR876")
                .amount(new BigDecimal("1000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .completedAt(LocalDateTime.now().minusMinutes(20))
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction2 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.WITHDRAWAL)
                .referenceNumber("TXN20260941UIOR876")
                .amount(new BigDecimal("1800"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction3 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.REFUND)
                .referenceNumber("TXN20260942MNBR876")
                .amount(new BigDecimal("500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        transactionRepository.saveAll(List.of(transaction1, transaction2, transaction3));
        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.amountGreaterThanOrEqualTo(new BigDecimal("1000"));
        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result.getContent()).isNotEmpty();
        assertThat(result.getContent()).extracting(Transaction::getTransactionId)
                .containsExactlyInAnyOrder(transaction1.getTransactionId(), transaction2.getTransactionId());
    }

    @Test
    void shouldReturnTransactionsWithAmountLessThanOrEqualToMaximumAmount(){
        User user = User.builder()
                .username("max")
                .password("than")
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("return")
                .lastName("with")
                .phone("9700723731")
                .email("return@than.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .customer(savedCustomer)
                .currency(Currency.INR)
                .balance(new BigDecimal("5000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST0004")
                .build();
        Account savedAccount = accountRepository.save(account);

        Transaction transaction1 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20260954UYTR876")
                .amount(new BigDecimal("1000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .completedAt(LocalDateTime.now().minusMinutes(20))
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction2 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.WITHDRAWAL)
                .referenceNumber("TXN20260954UIOR876")
                .amount(new BigDecimal("1800"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction3 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.REFUND)
                .referenceNumber("TXN20260954MNBR876")
                .amount(new BigDecimal("500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        transactionRepository.saveAll(List.of(transaction1, transaction2, transaction3));
        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.amountLessThanOrEqualTo(new BigDecimal("1500"));

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result.getContent()).isNotEmpty();
        assertThat(result.getContent()).extracting(Transaction::getTransactionId).containsExactlyInAnyOrder(transaction1.getTransactionId(), transaction3.getTransactionId());
    }

    @Test
    void shouldReturnTransactionsMatchingAllCombinedFilters(){
        User user = User.builder()
                .username("combined")
                .password("filters")
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("combine")
                .lastName("filter")
                .phone("9065723731")
                .email("combine@filters.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .customer(savedCustomer)
                .currency(Currency.INR)
                .balance(new BigDecimal("5000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST0005")
                .build();
        Account savedAccount = accountRepository.save(account);

        Transaction transaction1 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.TRANSFER)
                .referenceNumber("TXN202601001JHGR876")
                .amount(new BigDecimal("1000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .completedAt(LocalDateTime.now().minusMinutes(20))
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction2 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.TRANSFER)
                .referenceNumber("TXN20261002IJHGFR876")
                .amount(new BigDecimal("500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction3 = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .transactionType(TransactionType.TRANSFER)
                .referenceNumber("TXN20261003TGHU7361")
                .amount(new BigDecimal("1500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction4 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .referenceNumber("TXN20261005ZSDCF7361")
                .amount(new BigDecimal("1500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();

        transactionRepository.saveAllAndFlush(List.of(transaction1, transaction2, transaction3,transaction4));

        entityManager.clear();

        Specification<Transaction> specification = Specification.allOf(TransactionSpecification.hasType(TransactionType.TRANSFER),
                TransactionSpecification.hasStatus(TransactionStatus.SUCCESS),
                TransactionSpecification.amountGreaterThanOrEqualTo(new BigDecimal("1000.00")));

        Page<Transaction> result = transactionRepository.findAll(specification, PageRequest.of(0, 10));

        assertThat(result.getContent()).isNotEmpty();
//        assertThat(result.getContent()).extracting(Transaction::getTransactionId)
//                .containsExactlyInAnyOrder(transaction1.getTransactionId());
    }
    @Test
    void shouldReturnTransactionsWithPaginationAndSorting(){
        User user = User.builder()
                .username("page")
                .password("sort")
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("page")
                .lastName("sort")
                .phone("9065613731")
                .email("page@sort.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .customer(savedCustomer)
                .currency(Currency.INR)
                .balance(new BigDecimal("5000"))
                .accountType(AccountType.SAVINGS)
                .accountStatus(AccountStatus.ACTIVE)
                .accountNumber("TEST0006")
                .build();
        Account savedAccount = accountRepository.save(account);

        Transaction transaction1 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.TRANSFER)
                .referenceNumber("TXN202601017IKJY8761")
                .amount(new BigDecimal("1000"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .completedAt(LocalDateTime.now().minusMinutes(20))
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction2 = Transaction.builder()
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.REVERSAL)
                .referenceNumber("TXN20261018NJHG016")
                .amount(new BigDecimal("500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();
        Transaction transaction3 = Transaction.builder()
                .transactionStatus(TransactionStatus.FAILED)
                .transactionType(TransactionType.WITHDRAWAL)
                .referenceNumber("TXN20261019YHTGI0473")
                .amount(new BigDecimal("1500"))
                .channel(Channel.ATM)
                .currency(Currency.INR)
                .initiatedBy(InitiatedBy.CUSTOMER)
                .destinationAccount(savedAccount)
                .remarks("Specification Test")
                .build();


        transactionRepository.saveAllAndFlush(List.of(transaction1, transaction2, transaction3));

        entityManager.clear();

        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "amount"));

        Page<Transaction> result = transactionRepository.findAll((Specification<Transaction>) null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(3);

        assertThat(result.getTotalPages()).isEqualTo(2);

        assertThat(result.getContent())
                .extracting(Transaction::getAmount)
                .containsExactly(new BigDecimal("1500.00"), new BigDecimal("1000.00"));
    }

    @Test
    void shouldFindOnlyTransactionsOwnedByAuthenticatedCustomer() {

        User user1 = new User();
        user1.setUsername("customer1");
        user1.setPassword("password");
        user1.setRole(Role.ROLE_CUSTOMER);
        User savedUser1 = userRepository.save(user1);

        User user2 = new User();
        user2.setUsername("customer2");
        user2.setPassword("password");
        user2.setRole(Role.ROLE_CUSTOMER);
        User savedUser2 = userRepository.save(user2);

        Customer customer1 = new Customer();
        customer1.setFirstName("John");
        customer1.setLastName("Doe");
        customer1.setEmail("customer1@test.com");
        customer1.setPhone("9000000001");
        customer1.setUser(savedUser1);
        Customer savedCustomer1 = customerRepository.save(customer1);

        Customer customer2 = new Customer();
        customer2.setFirstName("Jane");
        customer2.setLastName("Doe");
        customer2.setEmail("customer2@test.com");
        customer2.setPhone("9000000002");
        customer2.setUser(savedUser2);
        Customer savedCustomer2 = customerRepository.save(customer2);

        Account account1 = new Account();
        account1.setAccountNumber("123456789012");
        account1.setAccountType(AccountType.SAVINGS);
        account1.setAccountStatus(AccountStatus.ACTIVE);
        account1.setBalance(new BigDecimal("10000.00"));
        account1.setCustomer(savedCustomer1);
        account1.setCurrency(Currency.INR);
        Account savedAccount1 = accountRepository.save(account1);

        Account account2 = new Account();
        account2.setAccountNumber("987654321098");
        account2.setAccountType(AccountType.SAVINGS);
        account2.setAccountStatus(AccountStatus.ACTIVE);
        account2.setBalance(new BigDecimal("10000.00"));
        account2.setCustomer(savedCustomer2);
        account2.setCurrency(Currency.INR);
        Account savedAccount2 = accountRepository.save(account2);

        Transaction transaction1 = new Transaction();
        transaction1.setAmount(new BigDecimal("1000.00"));
        transaction1.setTransactionType(TransactionType.WITHDRAWAL);
        transaction1.setTransactionStatus(TransactionStatus.SUCCESS);
        transaction1.setReferenceNumber("TXN12345678ABCDEF12");
        transaction1.setSourceAccount(savedAccount1);
        transaction1.setCurrency(Currency.INR);
        transaction1.setChannel(Channel.WEB);
        transaction1.setInitiatedBy(InitiatedBy.CUSTOMER);
        transactionRepository.save(transaction1);

        entityManager.flush();
        assertEquals(1, transactionRepository.count());

        assertTrue(entityManager.contains(transaction1));
        assertNotNull(transaction1.getTransactionId());

        Transaction transaction2 = new Transaction();
        transaction2.setAmount(new BigDecimal("2000.00"));
        transaction2.setTransactionType(TransactionType.WITHDRAWAL);
        transaction2.setTransactionStatus(TransactionStatus.SUCCESS);
        transaction2.setReferenceNumber("TXN87654321ABCDEF34");
        transaction2.setSourceAccount(savedAccount2);
        transaction2.setCurrency(Currency.INR);
        transaction2.setChannel(Channel.WEB);
        transaction2.setInitiatedBy(InitiatedBy.CUSTOMER);
        transactionRepository.save(transaction2);

        entityManager.flush();
        entityManager.clear();

        List<Transaction> allTransactions = transactionRepository.findAll();

        assertEquals(2, allTransactions.size());
        assertEquals("customer1", allTransactions.getFirst().getSourceAccount().getCustomer().getUser().getUsername());

        Specification<Transaction> specification = TransactionSpecification.hasCustomerUsername("customer1");
        List<Transaction> transactions = transactionRepository.findAll(specification);

        assertEquals(1, transactions.size());
        assertEquals("TXN12345678ABCDEF12", transactions.getFirst().getReferenceNumber());
    }

    @Test
    void shouldFindTransactionWhenAuthenticatedCustomerOwnsDestinationAccount() {

        User user = new User();
        user.setUsername("customer1");
        user.setPassword("password");
        user.setRole(Role.ROLE_CUSTOMER);
        User savedUser = userRepository.save(user);

        Customer customer = new Customer();
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("destination@test.com");
        customer.setPhone("9000000003");
        customer.setUser(savedUser);
        Customer savedCustomer = customerRepository.save(customer);

        Account account = new Account();
        account.setAccountNumber("123456789012");
        account.setAccountType(AccountType.SAVINGS);
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("10000.00"));
        account.setCustomer(savedCustomer);
        account.setCurrency(Currency.INR);
        Account savedAccount = accountRepository.save(account);

        Transaction transaction = new Transaction();
        transaction.setAmount(new BigDecimal("1500.00"));
        transaction.setTransactionType(TransactionType.DEPOSIT);
        transaction.setTransactionStatus(TransactionStatus.SUCCESS);
        transaction.setReferenceNumber("TXN11112222ABCDEF33");
        transaction.setSourceAccount(null);
        transaction.setDestinationAccount(savedAccount);
        transaction.setCurrency(Currency.INR);
        transaction.setChannel(Channel.WEB);
        transaction.setInitiatedBy(InitiatedBy.CUSTOMER);

        transactionRepository.save(transaction);

        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.hasCustomerUsername("customer1");

        List<Transaction> transactions = transactionRepository.findAll(specification);

        assertEquals(1, transactions.size());
        assertEquals("TXN11112222ABCDEF33", transactions.getFirst().getReferenceNumber());
    }

    @Test
    void shouldNotFindTransactionsOwnedByAnotherCustomer() {

        User user1 = new User();
        user1.setUsername("customer1");
        user1.setPassword("password");
        user1.setRole(Role.ROLE_CUSTOMER);
        User savedUser1 = userRepository.save(user1);

        Customer customer1 = new Customer();
        customer1.setFirstName("John");
        customer1.setLastName("Doe");
        customer1.setEmail("owner@test.com");
        customer1.setPhone("9000000004");
        customer1.setUser(savedUser1);
        Customer savedCustomer1 = customerRepository.save(customer1);

        Account account1 = new Account();
        account1.setAccountNumber("123456789012");
        account1.setAccountType(AccountType.SAVINGS);
        account1.setAccountStatus(AccountStatus.ACTIVE);
        account1.setBalance(new BigDecimal("10000.00"));
        account1.setCustomer(savedCustomer1);
        account1.setCurrency(Currency.INR);
        Account savedAccount1 = accountRepository.save(account1);

        Transaction transaction = new Transaction();
        transaction.setAmount(new BigDecimal("2000.00"));
        transaction.setTransactionType(TransactionType.WITHDRAWAL);
        transaction.setTransactionStatus(TransactionStatus.SUCCESS);
        transaction.setReferenceNumber("TXN22223333ABCDEF44");
        transaction.setSourceAccount(savedAccount1);
        transaction.setCurrency(Currency.INR);
        transaction.setChannel(Channel.WEB);
        transaction.setInitiatedBy(InitiatedBy.CUSTOMER);

        transactionRepository.save(transaction);

        entityManager.flush();
        entityManager.clear();

        Specification<Transaction> specification = TransactionSpecification.hasCustomerUsername("customer2");

        List<Transaction> transactions = transactionRepository.findAll(specification);

        assertTrue(transactions.isEmpty());
    }

    @Test
    void shouldFindOnlyPendingTransactionsBeforeCutoff() {
        LocalDateTime cutoff = LocalDateTime.now().plusMinutes(1);

        Transaction eligible = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.PENDING)
                .currency(Currency.INR)
                .referenceNumber("TXN20261026PEND0001")
                .channel(Channel.WEB)
                .build();

        Transaction successful = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("2000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now())
                .currency(Currency.INR)
                .referenceNumber("TXN20261026SUCC0001")
                .channel(Channel.WEB)
                .build();

        transactionRepository.saveAll(List.of(eligible, successful));
        entityManager.flush();
        entityManager.clear();

        List<Transaction> result = transactionRepository.findByTransactionStatusAndCreatedAtBefore(
                                TransactionStatus.PENDING, cutoff);

        assertThat(result).extracting(Transaction::getReferenceNumber).containsExactly("TXN20261026PEND0001");
    }

    @Test
    void shouldDetectSuccessfulOrPendingCompensationOfEitherType() {
        Transaction original = transactionRepository.save(Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .referenceNumber("TXN20261031CROSS0001")
                .channel(Channel.WEB)
                .build());

        List<TransactionType> compensationTypes = List.of(TransactionType.REFUND, TransactionType.REVERSAL);
        List<TransactionStatus> activeStatuses = List.of(TransactionStatus.SUCCESS, TransactionStatus.PENDING);

        assertFalse(transactionRepository.existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(original, compensationTypes, activeStatuses));

        transactionRepository.saveAndFlush(Transaction.builder()
                .initiatedBy(InitiatedBy.ADMIN)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.REFUND)
                .transactionStatus(TransactionStatus.FAILED)
                .failureReason(FailureReason.UNKNOWN)
                .currency(Currency.INR)
                .originalTransaction(original)
                .referenceNumber("TXN20261031CROSS0002")
                .channel(Channel.WEB)
                .build());

        assertFalse(transactionRepository.existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(original, compensationTypes, activeStatuses));

        transactionRepository.saveAndFlush(Transaction.builder()
                .initiatedBy(InitiatedBy.ADMIN)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.REVERSAL)
                .transactionStatus(TransactionStatus.PENDING)
                .currency(Currency.INR)
                .originalTransaction(original)
                .referenceNumber("TXN20261031CROSS0003")
                .channel(Channel.WEB)
                .build());

        assertTrue(transactionRepository.existsByOriginalTransactionAndTransactionTypeInAndTransactionStatusIn(original, compensationTypes, activeStatuses));
    }
}
