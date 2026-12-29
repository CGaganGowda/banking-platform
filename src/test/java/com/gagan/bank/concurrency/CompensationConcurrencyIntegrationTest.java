package com.gagan.bank.concurrency;

import com.gagan.bank.dto.RefundRequestDto;
import com.gagan.bank.enums.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.repository.UserRepository;
import com.gagan.bank.service.CompensationService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class CompensationConcurrencyIntegrationTest {

    @Autowired
    private CompensationService compensationService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAllInBatch();
    }

    @Test
    void concurrentRefunds_shouldAllowOnlyOneSuccessfulCompensation() throws Exception {

        User user = User.builder()
                .username("transaction_ref")
                .password(passwordEncoder.encode("ref#200"))
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("reference")
                .lastName("number")
                .phone("7993201026")
                .email("no.reference@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("110078706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account savedAccount = accountRepository.saveAndFlush(account);

        Transaction original = Transaction.builder()
                .initiatedBy(InitiatedBy.CUSTOMER)
                .amount(new BigDecimal("1000.00"))
                .transactionType(TransactionType.DEPOSIT)
                .transactionStatus(TransactionStatus.SUCCESS)
                .completedAt(LocalDateTime.now().minusMinutes(10))
                .currency(Currency.INR)
                .destinationAccount(savedAccount)
                .referenceNumber("TXN20260929CONCUR01")
                .channel(Channel.WEB)
                .remarks("Concurrent Refund Test")
                .build();

        final Transaction savedOriginal =
                transactionRepository.saveAndFlush(original);

        String originalTransactionNo = savedOriginal.getReferenceNumber();

        RefundRequestDto request1 = new RefundRequestDto(
                originalTransactionNo,
                "Concurrent Refund Test 1",
                Channel.WEB
        );

        RefundRequestDto request2 = new RefundRequestDto(
                originalTransactionNo,
                "Concurrent Refund Test 2",
                Channel.WEB
        );

        CountDownLatch startLatch = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<?> future1 = executor.submit(() -> {
                await(startLatch);
                return compensationService.refund(request1);
            });

            Future<?> future2 = executor.submit(() -> {
                await(startLatch);
                return compensationService.refund(request2);
            });

            startLatch.countDown();

            int successfulRequests = 0;

            try {
                future1.get();
                successfulRequests++;
            } catch (ExecutionException ignored) {
            }

            try {
                future2.get();
                successfulRequests++;
            } catch (ExecutionException ignored) {
            }

            assertEquals(1, successfulRequests);

        } finally {
            executor.shutdown();
        }

        List<Transaction> successfulRefunds =
                transactionRepository.findAll().stream()
                        .filter(transaction ->
                                transaction.getOriginalTransaction() != null
                                        && transaction.getOriginalTransaction()
                                        .getTransactionId()
                                        .equals(savedOriginal.getTransactionId())
                                        && transaction.getTransactionType()
                                        == TransactionType.REFUND
                                        && transaction.getTransactionStatus()
                                        == TransactionStatus.SUCCESS)
                        .toList();

        assertEquals(1, successfulRefunds.size());
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Test thread was interrupted.",
                    e
            );
        }
    }
}
