package com.gagan.bank.repository;

import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.enums.AccountType;
import com.gagan.bank.enums.Currency;
import com.gagan.bank.enums.Role;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
@ActiveProfiles("test")
@SpringBootTest
public class AccountRepositoryTest {

    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private UserRepository userRepository;


    @Test
    void shouldFindAccountByAccountNumber() {
        User user = User.builder()
                .username("lostUpdate")
                .password("LostTest")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Lost")
                .lastName("Update")
                .phone("9833776231")
                .email("lost.update@yahoo.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountNumber("ACC009")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("3000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        Account savedAccount = accountRepository.save(account);

        Account persistedAccount = accountRepository.findByAccountNumber(savedAccount.getAccountNumber()).orElseThrow();

        assertNotNull(persistedAccount);
        assertEquals(savedAccount.getAccountId(), persistedAccount.getAccountId());
    }
    @Test
    void shouldReturnEmptyWhenAccountNumberIsNotFound(){
        String accountNumber = "ACC005";

        Optional<Account> persistedAccount = accountRepository.findByAccountNumber(accountNumber);
        assertTrue(persistedAccount.isEmpty());
    }
    @Test
    void shouldCountAccountsByCustomerId(){
        User user = User.builder()
                .username("Count")
                .password("customer")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Account")
                .lastName("count")
                .phone("9900146231")
                .email("count@updatte.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account accountA = Account.builder()
                .accountNumber("ACC008")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("3000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(accountA);

        Account accountB = Account.builder()
                .accountNumber("ACC0015")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("5000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(accountB);

        int count = accountRepository.countByCustomer_Id(savedCustomer.getId());
        assertEquals(2, count);
    }
    @Test
    void shouldCountAccountsByCustomerIdAndAccountType(){
        User user = User.builder()
                .username("Account")
                .password("Type")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("ID")
                .lastName("repository")
                .phone("9900336231")
                .email("count@type.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account accountA = Account.builder()
                .accountNumber("ACC019")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("3000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(accountA);

        Account accountB = Account.builder()
                .accountNumber("ACC0020")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.CURRENT)
                .balance(new BigDecimal("5000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(accountB);

        int countSavings = accountRepository.countByCustomer_IdAndAccountType(savedCustomer.getId(), AccountType.SAVINGS);
        assertEquals(1, countSavings);

        int countCurrent = accountRepository.countByCustomer_IdAndAccountType(savedCustomer.getId(),AccountType.CURRENT);
        assertEquals(1, countCurrent);
    }
    @Test
    void shouldFindAccountsByCustomerIdWithPagination(){
        User user = User.builder()
                .username("Page")
                .password("pages")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Pageable")
                .lastName("repo")
                .phone("9210336231")
                .email("page@nate.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account accountA = Account.builder()
                .accountNumber("ACC021")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("3000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(accountA);

        Account accountB = Account.builder()
                .accountNumber("ACC0022")
                .accountStatus(AccountStatus.ACTIVE)
                .accountType(AccountType.CURRENT)
                .balance(new BigDecimal("5000"))
                .currency(Currency.INR)
                .customer(savedCustomer)
                .build();
        accountRepository.save(accountB);

        Pageable pageable = PageRequest.of(0, 10);

        Page<Account> accounts = accountRepository.findByCustomer_Id(savedCustomer.getId(), pageable);
        assertEquals(2, accounts.getTotalElements());
        assertEquals(2, accounts.getContent().size());
        assertTrue(accounts.stream().allMatch(account -> account.getAccountStatus().equals(AccountStatus.ACTIVE)));
        assertTrue(accounts.stream().allMatch(account-> account.getCustomer().getId().equals(savedCustomer.getId())));
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldHaveTheIndexesCreatedByTheMigrations() {
        // JDBC metadata works on every database (H2 locally, PostgreSQL in CI); INFORMATION_SCHEMA views do not.
        Set<String> transactionIndexes = jdbcTemplate.execute((ConnectionCallback<Set<String>>) connection -> {
            DatabaseMetaData metaData = connection.getMetaData();
            Set<String> names = new HashSet<>();
            // H2 stores unquoted identifiers in upper case, PostgreSQL in lower case.
            for (String table : List.of("TRANSACTIONS", "transactions")) {
                try (ResultSet indexes = metaData.getIndexInfo(connection.getCatalog(), connection.getSchema(), table, false, false)) {
                    while (indexes.next()) {
                        String indexName = indexes.getString("INDEX_NAME");
                        if (indexName != null) {
                            names.add(indexName.toLowerCase(Locale.ROOT));
                        }
                    }
                }
            }
            return names;
        });

        assertNotNull(transactionIndexes);
        assertTrue(transactionIndexes.contains("idx_transactions_status_created_at"), "missing V3 index, found: " + transactionIndexes);
        assertTrue(transactionIndexes.contains("idx_transactions_created_at"), "missing V3 index, found: " + transactionIndexes);
    }
}
