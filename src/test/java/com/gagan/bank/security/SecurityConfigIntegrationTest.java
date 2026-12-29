package com.gagan.bank.security;


import com.gagan.bank.enums.*;
import com.gagan.bank.model.*;
import com.gagan.bank.repository.AccountRepository;
import com.gagan.bank.repository.CustomerRepository;
import com.gagan.bank.repository.TransactionRepository;
import com.gagan.bank.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@ActiveProfiles("test")
@SpringBootTest
public class SecurityConfigIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ApplicationContext applicationContext;
    @Value("${security.jwt.issuer}")
    private String issuer;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AuthenticationManager authenticationManager;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private TransactionRepository transactionRepository;


    @Test
    void shouldReturn401WhenAccessingProtectedEndpointWithoutToken() throws Exception{
        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldEncodeAndDecodeJwtSuccessfully(){

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);
        JwtDecoder jwtDecoder = applicationContext.getBean(JwtDecoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        Jwt decoded = jwtDecoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo("test");
        assertThat(decoded.getIssuer().toString()).isEqualTo(issuer);
    }

    @Test
    void shouldAuthenticateUserWithValidUsernameAndPassword() {

        User user = new User();
        user.setUsername("test_user");
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setRole(Role.ROLE_CUSTOMER);

        userRepository.save(user);

        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken("test_user", "Password@123"));

        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getName()).isEqualTo("test_user");
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_CUSTOMER");
    }
    @Test
    void shouldLoginSuccessfullyWithValidCredentials() throws Exception {

        User user = new User();
        user.setUsername("test_login");
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setRole(Role.ROLE_CUSTOMER);

        userRepository.save(user);

        mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "username": "test_login",
                                        "password": "Password@123"
                                    }
                                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }
    @Test
    void shouldReturn401WhenLoginCredentialsAreInvalid() throws Exception {

        User user = new User();
        user.setUsername("login_test");
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setRole(Role.ROLE_CUSTOMER);

        userRepository.save(user);

        mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                        "username": "login_test",
                                        "password": "WrongPassword@123"
                                    }
                                    """)).andExpect(status().isUnauthorized());
    }
    @Test
    void shouldReturn401WhenJwtSignatureIsInvalid() throws Exception {

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();

        String validToken = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        String[] tokenParts = validToken.split("\\.");
        String signature = tokenParts[2];
        char firstChar = signature.charAt(0);
        char tamperedChar = firstChar == 'a' ? 'b' : 'a';
        String tamperedSignature = tamperedChar + signature.substring(1);
        String tamperedToken = tokenParts[0] + "." + tokenParts[1] + "." + tamperedSignature;

        mockMvc.perform(get("/api/v1/accounts/1")
                                .header(HttpHeaders.AUTHORIZATION,
                                        "Bearer " + tamperedToken
                                )).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn401WhenJwtIsExpired() throws Exception {

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test")
                .issuedAt(now.minusSeconds(120))
                .expiresAt(now.minusSeconds(60))
                .build();

        String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + expiredToken
                        )).andExpect(status().isUnauthorized());
    }


    @Test
    void shouldAllowAccessToProtectedEndpointWithValidJwt() throws Exception {

        User user = User.builder()
                .username("test")
                .password(passwordEncoder.encode("Password#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("test")
                .lastName("user")
                .phone("1234567890")
                .email("test@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("TXN20260921BHK098")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account savedAccount = accountRepository.save(account);


        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test")
                .issuedAt(now)
                .claim("roles", Collections.singleton(Role.ROLE_CUSTOMER))
                .expiresAt(now.plusSeconds(900))
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/"+savedAccount.getAccountNumber())
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )).andExpect(status().isOk());
    }
    @Test
    void shouldAuthenticateRequestWithValidJwt() throws Exception {

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/1")
                .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )).andExpect(authenticated().withUsername("test"));
    }
    @Test
    void shouldReturn401WhenJwtIssuerIsInvalid() throws Exception {

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("invalid-issuer")
                .subject("test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .build();

        String invalidIssuerToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + invalidIssuerToken
                        )).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn401WhenBearerTokenIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer "))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldRejectJwtWithInvalidIssuer() throws Exception {

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("invalid-issuer")
                .subject("test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectJwtWithoutSubject() throws Exception {

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("banking-platform-test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void shouldRejectMalformedBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-valid-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRequestWithoutAuthorizationHeader() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldMapRoleFromJwtToSpringSecurityAuthority() throws Exception {

        User user = User.builder()
                .username("jwt")
                .password(passwordEncoder.encode("Jwt#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("jwt")
                .lastName("jjwt")
                .phone("0987654321")
                .email("jwt@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("TXN20260922BHK098")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/"+account.getAccountNumber()).header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )).andExpect(authenticated().withAuthorities(Collections.singleton(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
    }
    @Test
    void shouldThrow403WhenAccountStatusUpdateIsAccessedByCustomer() throws Exception {
        User user = User.builder()
                .username("forbidden")
                .password(passwordEncoder.encode("Forbid#403"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("forbid")
                .lastName("en")
                .phone("6779054321")
                .email("forbid@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("125556789012")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();
        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(patch("/api/v1/accounts/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "accountNumber":"123456789012",
                                    "accountStatus":"FROZEN"
                                }
                                """)).andExpect(status().isForbidden());
    }
    @Test
    void shouldSuccessfullyProcessWhenAccountStatusRequestIsRaisedByAdmin() throws Exception {
        User user = User.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin#200"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("admin")
                .lastName("bank")
                .phone("8712309856")
                .email("admin@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("098765432123")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();
        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(patch("/api/v1/accounts/status")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                    "accountNumber":"098765432123",
                                    "accountStatus":"FROZEN"
                                }
                                """)).andExpect(status().isOk());
    }
    @Test
    void shouldThrow403ForbiddenWhenAccountCloseIsAccessedByCustomer() throws Exception {
        User user = User.builder()
                .username("customer_close")
                .password(passwordEncoder.encode("close#403"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("close")
                .lastName("account")
                .phone("0981236574")
                .email("close@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("0"))
                .currency(Currency.INR)
                .accountNumber("123765432123")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();
        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(patch("/api/v1/accounts/{accountNumber}/close",account.getAccountNumber())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        ).andExpect(status().isForbidden());
    }

    @Test
    void shouldSuccessfullyProcessCloseAccountThroughAdminAccess() throws Exception {
        User user = User.builder()
                .username("close_account")
                .password(passwordEncoder.encode("close#204"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("account")
                .lastName("closed")
                .phone("9008581232")
                .email("closed@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("0"))
                .currency(Currency.INR)
                .accountNumber("123765432765")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();
        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(patch("/api/v1/accounts/{accountNumber}/close",account.getAccountNumber())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        ).andExpect(status().isNoContent());
    }
    @Test
    void shouldThrow403WhenCustomerListIsAccessedByCustomer() throws Exception {

        User user = User.builder()
                .username("customer_list_forbidden")
                .password(passwordEncoder.encode("Customer#403"))
                .role(Role.ROLE_CUSTOMER)
                .build();

        User savedUser = userRepository.save(user);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/customers")
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + token
                        )).andExpect(status().isForbidden());
    }
    @Test
    void shouldSuccessfullyProcessGetAllCustomersThroughAdminAccess() throws Exception {
        User user = User.builder()
                .username("all_account")
                .password(passwordEncoder.encode("all#200"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("get")
                .lastName("all")
                .phone("9808581232")
                .email("get@gmail.com")
                .user(savedUser)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("123769992765")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();
        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/customers")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        ).andExpect(status().isOk());
    }

    @Test
    void shouldThrow403WhenCustomerAccessesAnotherCustomersDetails() throws Exception {

        User owner = User.builder()
                .username("customer_owner")
                .password(passwordEncoder.encode("Owner#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedOwner = userRepository.save(owner);

        Customer customer = Customer.builder()
                .firstName("Owner")
                .lastName("Customer")
                .phone("9809581232")
                .email("owner@gmail.com")
                .user(savedOwner)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        User authenticatedUser = User.builder()
                .username("customer_requester")
                .password(passwordEncoder.encode("Requester#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedAuthenticatedUser = userRepository.save(authenticatedUser);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedAuthenticatedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/customers/{id}", savedCustomer.getId())
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    void shouldThrow403ForbiddenWhenCustomerAccessRefund() throws Exception {
        User user = User.builder()
                .username("refunded")
                .password(passwordEncoder.encode("refund#201"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("refunded")
                .lastName("success")
                .phone("6781154321")
                .email("refund.success@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("123499706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260811PKAGSN4H")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .sourceAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/refund")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "originalTransactionNo":"TXN20260811PKAGSN4H",
                        "remarks":"Refund security test",
                        "channel":"SCHEDULER"
                        }
                        """)
        ).andExpect(status().isForbidden());
    }
    @Test
    void shouldSuccessfullyProcessWhenAdminAccessRefund() throws Exception {
        User user = User.builder()
                .username("refund")
                .password(passwordEncoder.encode("refund#403"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("refund")
                .lastName("forbidden")
                .phone("6789054321")
                .email("refund.forbidden@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("123498706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260811O0VIL3DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/refund")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "originalTransactionNo":"TXN20260811O0VIL3DS",
                        "remarks":"Refund security test",
                        "channel":"BRANCH"
                        }
                        """)
        ).andExpect(status().isCreated());
    }


    @Test
    void shouldThrow403ForbiddenWhenCustomerAccessReversal() throws Exception {
        User user = User.builder()
                .username("reversal")
                .password(passwordEncoder.encode("reversal#403"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("reversal")
                .lastName("forbidden")
                .phone("6309054321")
                .email("reversal.forbidden@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("150098706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260911O0VIL3DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/reversal")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "originalTransactionNo":"TXN20260911O0VIL3DS",
                        "remarks":"Refund security test",
                        "channel":"UPI"
                        }
                        """)
        ).andExpect(status().isForbidden());
    }


    @Test
    void shouldSuccessfullyProcessWhenAdminAccessReversal() throws Exception {
        User user = User.builder()
                .username("success_reversal")
                .password(passwordEncoder.encode("reversal#201"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("access")
                .lastName("reversal")
                .phone("8889054321")
                .email("reversal.created@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("123078706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260925O0VIL3DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/reversal")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "originalTransactionNo":"TXN20260925O0VIL3DS",
                        "remarks":"Refund security test",
                        "channel":"BRANCH"
                        }
                        """)
        ).andExpect(status().isCreated());
    }

    @Test
    void shouldThrow403ForbiddenWhenAdminAccessDeposit() throws Exception {
        User user = User.builder()
                .username("deposit")
                .password(passwordEncoder.encode("deposit#403"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("deposit")
                .lastName("forbidden")
                .phone("6309061234")
                .email("deposit.forbidden@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("150092106500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/deposit")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "accountNumber":"150092106500",
                        "amount":"1000",
                        "remarks":"role based authorization test",
                        "channel":"UPI"
                        }
                        """)
        ).andExpect(status().isForbidden());
    }


    @Test
    void shouldSuccessfullyProcessWhenCustomerAccessDeposit() throws Exception {
        User user = User.builder()
                .username("transaction_deposit")
                .password(passwordEncoder.encode("deposit@201"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("transaction_test")
                .lastName("deposit")
                .phone("8119054321")
                .email("deposit.created@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("123078740030")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/deposit")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "accountNumber":"123078740030",
                        "amount":"1000",
                        "remarks":"Role based authorization test",
                        "channel":"UPI"
                        }
                        """)
        ).andExpect(status().isCreated());
    }



    @Test
    void shouldThrow403ForbiddenWhenAdminAccessWithdraw() throws Exception {
        User user = User.builder()
                .username("withdraw")
                .password(passwordEncoder.encode("withdraw#403"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("withdraw")
                .lastName("forbidden")
                .phone("6309077234")
                .email("withdraw.forbidden@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("150093306500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "accountNumber":"150093306500",
                        "amount":"1000",
                        "remarks":"role based authorization test"
                        "channel":"UPI"
                        }
                        """)
        ).andExpect(status().isForbidden());
    }


    @Test
    void shouldSuccessfullyProcessWhenCustomerAccessWithdraw() throws Exception {
        User user = User.builder()
                .username("withdrawal")
                .password(passwordEncoder.encode("withdrawal@201"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("withdrawal")
                .lastName("transaction_success")
                .phone("8999054321")
                .email("withdrawal.created@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("123078742230")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        accountRepository.save(account);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/withdrawal")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "accountNumber":"123078742230",
                        "amount":"1000",
                        "remarks":"Role based authorization test",
                        "channel":"UPI"
                        }
                        """)
        ).andExpect(status().isCreated());
    }


    @Test
    void shouldThrow403ForbiddenWhenAdminAccessTransfer() throws Exception {
        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("admin")
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/transfer")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isForbidden());
    }

    @Test
    void shouldSuccessfullyProcessWhenCustomerAccessTransfer() throws Exception {
        User user = User.builder()
                .username("transfer")
                .password(passwordEncoder.encode("transfer@201"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("transfer")
                .lastName("transfer_success")
                .phone("8211054321")
                .email("transfer.created@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account source = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("147078742230")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account destination = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("147079042230")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        accountRepository.saveAll(List.of(source,destination));

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/transfer")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "sourceAccountNo":"147078742230",
                        "destinationAccountNo":"147079042230",
                        "amount":"1000",
                        "remarks":"Role based authorization test",
                        "channel":"UPI"
                        }
                        """)
        ).andExpect(status().isCreated());
    }

    @Test
    void shouldSuccessfullyProcessWhenAdminAccessGetTransactionByID() throws Exception {
        User user = User.builder()
                .username("transaction_id")
                .password(passwordEncoder.encode("id#200"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("trans")
                .lastName("success")
                .phone("7773201026")
                .email("transaction.id@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("141078706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260926O0VIL3DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/transactions/{transactionId}",transaction.getTransactionId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void shouldSuccessfullyProcessWhenCustomerAccessGetTransactionByID() throws Exception {
        User user = User.builder()
                .username("transaction_ById")
                .password(passwordEncoder.encode("Byd#200"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("BYD")
                .lastName("isSuccess")
                .phone("7043201026")
                .email("transaction.Byd@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("141049706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260926O0VML3DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/transactions/{transactionId}",transaction.getTransactionId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void shouldThrow401UnAuthorizedWhenTransactionByIdRequestIsNotAuthenticated() throws Exception {
        User user = User.builder()
                .username("Unauthorized")
                .password(passwordEncoder.encode("authorized#401"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("request")
                .lastName("isUnauthorized")
                .phone("7043201826")
                .email("request.is@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("141015706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260926O0VML7DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);


        mockMvc.perform(get("/api/v1/transactions/{transactionId}",transaction.getTransactionId())).andExpect(status().isUnauthorized());
    }


    @Test
    void shouldSuccessfullyProcessWhenAdminAccessGetTransactionByReference() throws Exception {
        User user = User.builder()
                .username("transaction_reff")
                .password(passwordEncoder.encode("ref#200"))
                .role(Role.ROLE_ADMIN)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("reference")
                .lastName("number")
                .phone("7073201026")
                .email("no9.reference@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("111178706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260926O0ALP8MS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_ADMIN))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/transactions/reference/{referenceNo}",transaction.getReferenceNumber())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void shouldSuccessfullyProcessWhenCustomerAccessGetTransactionByReference() throws Exception {
        User user = User.builder()
                .username("transaction_ByReference")
                .password(passwordEncoder.encode("ByRef#200"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("BYR")
                .lastName("successIs")
                .phone("6333201026")
                .email("transaction.ByRef@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("140649706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260926O0VML8MP")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles",List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/transactions/reference/{referenceNo}",transaction.getReferenceNumber())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void shouldThrow401UnAuthorizedWhenTransactionByReferenceRequestIsNotAuthenticated() throws Exception {
        User user = User.builder()
                .username("NotAuthorized")
                .password(passwordEncoder.encode("NotAuthorized#401"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Service")
                .lastName("NotAuthorized")
                .phone("6041201826")
                .email("service.is@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("4000"))
                .currency(Currency.INR)
                .accountNumber("159015706500")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account saved = accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .remarks("test")
                .channel(Channel.ATM)
                .referenceNumber("TXN20260926O0ASD7DS")
                .currency(Currency.INR)
                .transactionStatus(TransactionStatus.SUCCESS)
                .transactionType(TransactionType.DEPOSIT)
                .amount(new BigDecimal("1000"))
                .initiatedBy(InitiatedBy.EMPLOYEE)
                .destinationAccount(saved)
                .build();

        transactionRepository.save(transaction);


        mockMvc.perform(get("/api/v1/transactions/reference/{referenceNo}",transaction.getTransactionId())).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldSuccessfullyProcessWhenCustomerAccessTransactionSearch() throws Exception {
        User user = User.builder()
                .username("Transaction_ByRef")
                .password(passwordEncoder.encode("ByRef#200"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        userRepository.save(user);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(user.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(post("/api/v1/transactions/search")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                    "transactionType":"DEPOSIT"
                    }
                    """)).andExpect(status().isOk());
    }

    @Test
    void shouldRejectCustomerAccessToAnotherCustomersAccount() throws Exception {

        User userA = User.builder()
                .username("customerA")
                .password(passwordEncoder.encode("Password#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedUserA = userRepository.save(userA);

        Customer customerA = Customer.builder()
                .firstName("Customer")
                .lastName("A")
                .phone("1111111111")
                .email("customerA@gmail.com")
                .user(savedUserA)
                .build();
        Customer savedCustomerA = customerRepository.save(customerA);

        Account accountA = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("123456789012")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomerA)
                .build();
        Account savedAccountA = accountRepository.save(accountA);

        User userB = User.builder()
                .username("customerB")
                .password(passwordEncoder.encode("Password#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        userRepository.save(userB);

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("customerB")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/" + savedAccountA.getAccountNumber())
                        .header(HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )).andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowCustomerAccessToOwnAccount() throws Exception {

        User user = User.builder()
                .username("customer_A")
                .password(passwordEncoder.encode("Password#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();

        User savedUser = userRepository.save(user);

        Customer customer = Customer.builder()
                .firstName("Customer_A")
                .lastName("Success")
                .phone("2222222222")
                .email("customer_A@gmail.com")
                .user(savedUser)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        Account account = Account.builder()
                .accountStatus(AccountStatus.ACTIVE)
                .balance(new BigDecimal("1000"))
                .currency(Currency.INR)
                .accountNumber("123456789567")
                .accountType(AccountType.SAVINGS)
                .customer(savedCustomer)
                .build();

        Account savedAccount = accountRepository.save(account);

        JwtEncoder jwtEncoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("customer_A")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(900))
                .claim("roles", List.of("ROLE_CUSTOMER"))
                .build();

        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/accounts/" + savedAccount.getAccountNumber())
                                .header(HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )).andExpect(status().isOk());
    }

    @Test
    void shouldThrow403WhenCustomerAccessesAnotherCustomersAddress() throws Exception {

        User owner = User.builder()
                .username("address_owner")
                .password(passwordEncoder.encode("Owner#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedOwner = userRepository.save(owner);

        Address address = Address.builder()
                .address1("123 Main Street")
                .city("Bengaluru")
                .state("Karnataka")
                .country("India")
                .zipcode("560001")
                .build();

        Customer customer = Customer.builder()
                .firstName("Address")
                .lastName("Owner")
                .phone("9818581232")
                .email("address.owner@gmail.com")
                .user(savedOwner)
                .address(address)
                .build();
        Customer savedCustomer = customerRepository.save(customer);

        User authenticatedUser = User.builder()
                .username("address_requester")
                .password(passwordEncoder.encode("Requester#123"))
                .role(Role.ROLE_CUSTOMER)
                .build();
        User savedAuthenticatedUser = userRepository.save(authenticatedUser);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject(savedAuthenticatedUser.getUsername())
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        mockMvc.perform(get("/api/v1/customers/{id}/address", savedCustomer.getId())
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + token
                                )
                ).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    @Test
    void updateCustomer_shouldReturnForbidden_whenCustomerBelongsToAnotherUser() throws Exception {
        User owner = new User();
        owner.setUsername("test_owner");
        owner.setPassword(passwordEncoder.encode("password"));
        owner.setRole(Role.ROLE_CUSTOMER);
        owner = userRepository.save(owner);

        Customer customer = new Customer();
        customer.setUser(owner);
        customer.setFirstName("OldFirst");
        customer.setLastName("OldLast");
        customer.setEmail("email.test@gmail.com");
        customer.setPhone("9999999999");
        customer = customerRepository.save(customer);


        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("otherUser")
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        String request = """
        {
            "firstName": "NewFirst",
            "lastName": "NewLast"
        }
        """;

        mockMvc.perform(patch("/api/v1/customers/{id}", customer.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value("You are not authorized to update this customer"));
    }

    @Test
    void updateCustomer_shouldReturnOk_whenCustomerBelongsToAuthenticatedUser() throws Exception {
        User owner = new User();
        owner.setUsername("owner_test");
        owner.setPassword(passwordEncoder.encode("password"));
        owner.setRole(Role.ROLE_CUSTOMER);
        owner = userRepository.save(owner);

        Customer customer = new Customer();
        customer.setUser(owner);
        customer.setFirstName("OldFirst");
        customer.setLastName("OldLast");
        customer.setPhone("8888888888");
        customer.setEmail("gmail.test@email.com");
        customer = customerRepository.save(customer);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("owner_test")
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        String request = """
        {
            "firstName": "NewFirst",
            "lastName": "NewLast"
        }
        """;

        mockMvc.perform(patch("/api/v1/customers/{id}", customer.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(customer.getId()))
                .andExpect(jsonPath("$.firstName").value("NewFirst"))
                .andExpect(jsonPath("$.lastName").value("NewLast"))
                .andExpect(jsonPath("$.username").value("owner_test"));
    }

    @Test
    void updateCustomerAddress_shouldReturnForbidden_whenCustomerBelongsToAnotherUser()
            throws Exception {

        User owner = new User();
        owner.setUsername("test_user_9");
        owner.setPassword(passwordEncoder.encode("password"));
        owner.setRole(Role.ROLE_CUSTOMER);
        owner = userRepository.save(owner);

        Customer customer = new Customer();
        customer.setUser(owner);
        customer.setFirstName("OldUser9");
        customer.setLastName("OleUser9");
        customer.setEmail("old.user@99gmail.com");
        customer.setPhone("6666666666");


        Address address = new Address();
        address.setAddress1("Old Address");
        address.setCity("Bengaluru");
        address.setState("Karnataka");
        address.setCountry("India");
        address.setZipcode("560001");

        customer.setAddress(address);
        customer = customerRepository.save(customer);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("otherUser")
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        String request = """
        {
            "address1": "New Address",
            "city": "Mysore",
            "state": "Karnataka",
            "country": "India",
            "zipcode": "570001"
        }
        """;

        mockMvc.perform(patch("/api/v1/customers/{id}/address", customer.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value("You are not authorized to update this customer address"));
    }

    @Test
    void updateCustomerAddress_shouldReturnOk_whenCustomerBelongsToAuthenticatedUser()
            throws Exception {

        User owner = new User();
        owner.setUsername("test_ok");
        owner.setPassword(passwordEncoder.encode("password"));
        owner.setRole(Role.ROLE_CUSTOMER);
        owner = userRepository.save(owner);

        Customer customer = new Customer();
        customer.setUser(owner);
        customer.setPhone("7777777777");
        customer.setEmail("owner.77@gmail.com");
        customer.setFirstName("ok_test");
        customer.setLastName("test77");

        Address address = new Address();
        address.setAddress1("Old Address");
        address.setCity("Bengaluru");
        address.setState("Karnataka");
        address.setCountry("India");
        address.setZipcode("560001");

        customer.setAddress(address);
        customer = customerRepository.save(customer);

        JwtEncoder encoder = applicationContext.getBean(JwtEncoder.class);
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .subject("test_ok")
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of(Role.ROLE_CUSTOMER))
                .build();

        String token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        String request = """
        {
            "address1": "New Address",
            "city": "Mysore",
            "state": "Karnataka",
            "country": "India",
            "zipcode": "570001"
        }
        """;

        mockMvc.perform(patch("/api/v1/customers/{id}/address", customer.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(customer.getId()));
    }


}
