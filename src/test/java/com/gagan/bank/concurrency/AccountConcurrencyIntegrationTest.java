package com.gagan.bank.concurrency;

import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.enums.AccountType;
import com.gagan.bank.enums.Currency;
import com.gagan.bank.enums.Role;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.UserRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ActiveProfiles("test")
@SpringBootTest
public class AccountConcurrencyIntegrationTest {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldRejectStaleAccountUpdateWithOptimisticLocking() {

        Account savedAccount = transactionTemplate().execute(status -> {

            Customer savedCustomer = buildCustomer();

            Account account = Account.builder()
                    .accountNumber("ACC-CONC-001")
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("3000"))
                    .currency(Currency.INR)
                    .customer(savedCustomer)
                    .build();

            return accountRepository.saveAndFlush(account);
        });

        Account accountA = transactionTemplate().execute(status ->
        {
            Assertions.assertNotNull(savedAccount);
            return accountRepository.findById(savedAccount.getAccountId()).orElseThrow();
        });

        Account accountB = transactionTemplate().execute(status ->
        {
            Assertions.assertNotNull(savedAccount);
            return accountRepository.findById(savedAccount.getAccountId()).orElseThrow();
        });

        Assertions.assertNotNull(accountA);
        Assertions.assertNotNull(accountB);
        assertEquals(accountA.getVersion(), accountB.getVersion());
        accountA.setBalance(new BigDecimal("2000"));

        transactionTemplate().executeWithoutResult(status -> accountRepository.saveAndFlush(accountA));

        accountB.setBalance(new BigDecimal("2500"));

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> transactionTemplate().executeWithoutResult(status -> accountRepository.saveAndFlush(accountB)));

        Account finalAccount = transactionTemplate().execute(status ->
                {
                    Assertions.assertNotNull(savedAccount);
                    return accountRepository.findById(savedAccount.getAccountId())
                            .orElseThrow();
                }
        );

        Assertions.assertNotNull(finalAccount);
        assertEquals(new BigDecimal("2000.00"), finalAccount.getBalance());
    }


    private Customer buildCustomer(){
        User user = User.builder()
                .username("concurrencyUser")
                .password("password")
                .role(Role.ROLE_CUSTOMER)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Concurrency")
                .lastName("Test")
                .phone("9900776231")
                .email("concurrency@test.com")
                .user(savedUser)
                .build();

        return customerRepository.save(customer);
    }

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }
}
