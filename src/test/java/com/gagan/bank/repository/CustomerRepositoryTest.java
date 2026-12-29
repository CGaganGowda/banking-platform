package com.gagan.bank.repository;

import com.gagan.bank.enums.Role;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
@ActiveProfiles("test")
@SpringBootTest
public class CustomerRepositoryTest {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void shouldReturnTrueWhenCustomerExistsByEmail(){
        User user = User.builder()
                .username("Customer")
                .password("repository")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);
        Customer customer = Customer.builder()
                .firstName("Email")
                .lastName("Test")
                .phone("9210036231")
                .email("test@email.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Boolean exists = customerRepository.existsByEmail(savedCustomer.getEmail());

        assertTrue(exists);
    }
    @Test
    void shouldReturnFalseWhenCustomerExistsByEmail(){
        Boolean exists = customerRepository.existsByEmail("email.test@yahoo.com");

        assertFalse(exists);
    }


    @Test
    void shouldReturnTrueWhenCustomerExistsByPhone(){
        User user = User.builder()
                .username("custom")
                .password("repo")
                .role(Role.ROLE_ADMIN)
                .build();

        User savedUser = userRepository.save(user);
        Customer customer = Customer.builder()
                .firstName("Phone")
                .lastName("exists")
                .phone("9907461021")
                .email("phone@test.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Boolean exists = customerRepository.existsByPhone(savedCustomer.getPhone());

        assertTrue(exists);
    }
    @Test
    void shouldReturnFalseWhenCustomerExistsByPhone(){
        Boolean exists = customerRepository.existsByPhone("9088571571");

        assertFalse(exists);
    }
}
