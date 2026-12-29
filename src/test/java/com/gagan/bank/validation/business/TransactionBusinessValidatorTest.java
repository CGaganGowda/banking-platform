package com.gagan.bank.validation.business;


import com.gagan.bank.configuration.TransactionProperties;
import com.gagan.bank.dto.DepositRequestDto;
import com.gagan.bank.dto.TransactionValidationContext;
import com.gagan.bank.dto.TransferRequestDto;
import com.gagan.bank.dto.WithdrawalRequestDto;
import com.gagan.bank.enums.AccountStatus;
import com.gagan.bank.enums.AccountType;
import com.gagan.bank.enums.Channel;
import com.gagan.bank.enums.Currency;
import com.gagan.bank.exception.*;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.User;
import org.springframework.security.access.AccessDeniedException;
import com.gagan.bank.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class TransactionBusinessValidatorTest {

    @Mock
    private AccountRepository accountRepository;
    private TransactionProperties transactionProperties;
    private TransactionBusinessValidator transactionBusinessValidator;

    @BeforeEach
    public void setUp(){
        transactionProperties = new TransactionProperties();
        transactionBusinessValidator = new TransactionBusinessValidator(accountRepository, transactionProperties);
    }

    @Nested
    class ValidateDepositTests{

        @Test
        void shouldValidateDepositSuccessfully(){

            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("5000");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("1000"))
                    .currency(Currency.INR)
                    .build();

            DepositRequestDto depositRequestDto = new DepositRequestDto(accountNumber,depositAmount,"Deposit Business Validation Test", Channel.UPI);
            transactionProperties.getLimits().setSavings(new BigDecimal("50000"));
            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

            TransactionValidationContext context = transactionBusinessValidator.validateDeposit(depositRequestDto);

            assertNotNull(context);
            assertSame(account, context.getSecondaryAccount());
            assertNull(context.getPrimaryAccount());
            assertNull(context.getOriginalTransaction());
            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowAccountNotFoundExceptionWhenAccountDoesNotExist(){
            String accountNumber = "ACC009";

            DepositRequestDto depositRequestDto = new DepositRequestDto(accountNumber, new BigDecimal("1000"),"Deposit Business Validation Test", Channel.MOBILE);

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.empty());

            AccountNotFoundException exception = assertThrows(AccountNotFoundException.class,()-> transactionBusinessValidator.validateDeposit(depositRequestDto));
            assertEquals("Account not found with account no: "+accountNumber, exception.getMessage());

            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowInvalidAccountStatusExceptionWhenAccountStatusIsNotActive(){
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("3000");

            Account account = Account.builder()
                    .currency(Currency.INR)
                    .balance(new BigDecimal("1000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.INACTIVE)
                    .accountNumber(accountNumber)
                    .build();

            DepositRequestDto depositRequestDto = new DepositRequestDto();
            depositRequestDto.setAccountNumber(accountNumber);
            depositRequestDto.setAmount(depositAmount);
            depositRequestDto.setRemarks("Deposit Business Validation Test");
            depositRequestDto.setChannel(Channel.BRANCH);

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));
            InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> transactionBusinessValidator.validateDeposit(depositRequestDto));

            assertTrue(exception.getMessage().contains("ACTIVE"));
            assertTrue(exception.getMessage().contains("INACTIVE"));

            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowInvalidTransactionAmountExceptionWhenTransactionAmountIsGreaterThanLimit(){
            String accountNumber = "ACC001";
            BigDecimal depositAmount = new BigDecimal("1000000");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("1000"))
                    .currency(Currency.INR)
                    .build();

            DepositRequestDto depositRequestDto = new DepositRequestDto();
            depositRequestDto.setAccountNumber(accountNumber);
            depositRequestDto.setAmount(depositAmount);
            depositRequestDto.setRemarks("Deposit Business Validation Test");
            depositRequestDto.setChannel(Channel.ATM);

            transactionProperties.getLimits().setSavings(new BigDecimal("100000"));

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

            InvalidTransactionAmountException exception = assertThrows(InvalidTransactionAmountException.class, () -> transactionBusinessValidator.validateDeposit(depositRequestDto));

            assertTrue(exception.getMessage().contains("SAVINGS"));
            assertTrue(exception.getMessage().contains("100000"));

            verify(accountRepository).findByAccountNumber(accountNumber);
        }
    }

    @Nested
    class ValidateWithdrawalTests{

        @Test
        void validateWithdrawalSuccessfully(){

            String accountNumber = "ACC009";
            BigDecimal withdrawalAmount = new BigDecimal("1000.00");

            Account account = Account.builder()
                    .currency(Currency.INR)
                    .balance(new BigDecimal("2000.00"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountNumber(accountNumber)
                    .build();

            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
            withdrawalRequestDto.setAccountNumber(accountNumber);
            withdrawalRequestDto.setAmount(withdrawalAmount);
            withdrawalRequestDto.setRemarks("Withdrawal Business Validation Test");
            withdrawalRequestDto.setChannel(Channel.WEB);

            transactionProperties.getWithdrawal().getMinBalance().setSavings(BigDecimal.ZERO);
            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

            TransactionValidationContext context = transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto);

            assertNotNull(context);
            assertEquals(context.getPrimaryAccount(), account);
            assertNull(context.getSecondaryAccount());
            assertNull(context.getOriginalTransaction());
            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowAccountNotFoundExceptionWhenAccountDoesNotExist(){
            String accountNumber = "ACC999";
            BigDecimal withdrawalAmount = new BigDecimal("1000.00");

            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
            withdrawalRequestDto.setAccountNumber(accountNumber);
            withdrawalRequestDto.setAmount(withdrawalAmount);
            withdrawalRequestDto.setRemarks("Withdrawal Business Validation Test");
            withdrawalRequestDto.setChannel(Channel.WEB);

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.empty());

            AccountNotFoundException exception = assertThrows(AccountNotFoundException.class, () -> transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto));

            assertTrue(exception.getMessage().contains("ACC999"));
            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowInvalidAccountStatusExceptionWhenAccountStatusIsNotActive(){
            String accountNumber = "ACC001";
            BigDecimal withdrawalAmount = new BigDecimal("1000.00");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .balance(new BigDecimal("10000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.INACTIVE)
                    .currency(Currency.INR)
                    .build();

            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
            withdrawalRequestDto.setAccountNumber(accountNumber);
            withdrawalRequestDto.setAmount(withdrawalAmount);
            withdrawalRequestDto.setRemarks("Withdrawal Business Validation Test");
            withdrawalRequestDto.setChannel(Channel.BRANCH);

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

            InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto));
            assertTrue(exception.getMessage().contains("INACTIVE"));
            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowInsufficientBalanceExceptionWhenBalanceIsInsufficient(){
            String accountNumber = "ACC001";
            BigDecimal withdrawalAmount = new BigDecimal("1000.00");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .balance(new BigDecimal("500"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .build();

            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
            withdrawalRequestDto.setAccountNumber(accountNumber);
            withdrawalRequestDto.setAmount(withdrawalAmount);
            withdrawalRequestDto.setRemarks("Withdrawal Business Validation Test");
            withdrawalRequestDto.setChannel(Channel.BRANCH);

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

            InsufficientBalanceException exception = assertThrows(InsufficientBalanceException.class, () -> transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto));

            assertTrue(exception.getMessage().contains("Insufficient Funds"));
            verify(accountRepository).findByAccountNumber(accountNumber);
        }
        @Test
        void shouldThrowMinimumBalanceExceptionWhenMinimumBalanceIsLessThanLimit(){
            String accountNumber = "ACC001";
            BigDecimal withdrawalAmount = new BigDecimal("4500.00");

            Account account = Account.builder()
                    .accountNumber(accountNumber)
                    .balance(new BigDecimal("5000"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .currency(Currency.INR)
                    .build();

            WithdrawalRequestDto withdrawalRequestDto = new WithdrawalRequestDto();
            withdrawalRequestDto.setAccountNumber(accountNumber);
            withdrawalRequestDto.setAmount(withdrawalAmount);
            withdrawalRequestDto.setRemarks("Withdrawal Business Validation Test");
            withdrawalRequestDto.setChannel(Channel.BRANCH);

            transactionProperties.getWithdrawal().getMinBalance().setSavings(new BigDecimal("1000"));

            when(accountRepository.findByAccountNumber(accountNumber)).thenReturn(Optional.of(account));

            MinimumBalanceException exception = assertThrows(MinimumBalanceException.class, () -> transactionBusinessValidator.validateWithdrawal(withdrawalRequestDto));

            assertTrue(exception.getMessage().contains("Maintain minimum balance"));
            verify(accountRepository).findByAccountNumber(accountNumber);
        }
    }

    @Nested
    class ValidateTransferTests{

        @Test
        void shouldValidateTransferSuccessfully(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000.00");

            Account sourceAccount = Account.builder()
                    .accountNumber(sourceAccountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("2000"))
                    .currency(Currency.INR)
                    .build();
            Account destinationAccount = Account.builder()
                    .accountNumber(destinationAccountNumber)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("4000"))
                    .currency(Currency.INR)
                    .build();

            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            transactionProperties.getTransfer().getMinBalance().setSavings(BigDecimal.ZERO);
            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.of(sourceAccount));
            when(accountRepository.findByAccountNumber(destinationAccountNumber)).thenReturn(Optional.of(destinationAccount));

            TransactionValidationContext context = transactionBusinessValidator.validateTransfer(transferRequestDto);

            assertNotNull(context);
            assertSame(sourceAccount, context.getPrimaryAccount());
            assertSame(destinationAccount, context.getSecondaryAccount());
            assertNull(context.getOriginalTransaction());
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
        @Test
        void shouldThrowAccountNotFoundExceptionWhenSourceAccountIsNotFound(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000.00");

            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.empty());

            AccountNotFoundException exception = assertThrows(AccountNotFoundException.class, () -> transactionBusinessValidator.validateTransfer(transferRequestDto));

            assertTrue(exception.getMessage().contains("Account not found with account no:"));
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
        @Test
        void shouldThrowAccountNotFoundExceptionWhenDestinationAccountIsNotFound(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000.00");

            Account account = Account.builder()
                    .currency(Currency.INR)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .accountNumber(sourceAccountNumber)
                    .build();

            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.of(account));
            when(accountRepository.findByAccountNumber(destinationAccountNumber)).thenReturn(Optional.empty());

            AccountNotFoundException exception = assertThrows(AccountNotFoundException.class, () -> transactionBusinessValidator.validateTransfer(transferRequestDto));

            assertTrue(exception.getMessage().contains("Account not found with account no:"));
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
        @Test
        void shouldThrowInvalidAccountStatusExceptionWhenSourceAccountIsNotActive(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000.00");

            Account sourceAccount = Account.builder()
                    .currency(Currency.INR)
                    .accountStatus(AccountStatus.FROZEN)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .accountNumber(sourceAccountNumber)
                    .build();
            Account destinationAccount = Account.builder()
                    .currency(Currency.INR)
                    .balance(new BigDecimal("2500"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountNumber(destinationAccountNumber)
                    .build();


            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.of(sourceAccount));
            when(accountRepository.findByAccountNumber(destinationAccountNumber)).thenReturn(Optional.of(destinationAccount));

            InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> transactionBusinessValidator.validateTransfer(transferRequestDto));

            assertTrue(exception.getMessage().contains("Transactions are allowed only for ACTIVE accounts"));
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
        @Test
        void shouldThrowInvalidAccountStatusExceptionWhenDestinationAccountIsNotActive(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000.00");

            Account sourceAccount = Account.builder()
                    .currency(Currency.INR)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .accountNumber(sourceAccountNumber)
                    .build();
            Account destinationAccount = Account.builder()
                    .currency(Currency.INR)
                    .balance(new BigDecimal("2500"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.INACTIVE)
                    .accountNumber(destinationAccountNumber)
                    .build();


            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.of(sourceAccount));
            when(accountRepository.findByAccountNumber(destinationAccountNumber)).thenReturn(Optional.of(destinationAccount));

            InvalidAccountStatusException exception = assertThrows(InvalidAccountStatusException.class, () -> transactionBusinessValidator.validateTransfer(transferRequestDto));

            assertTrue(exception.getMessage().contains("Transactions are allowed only for ACTIVE accounts"));
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
        @Test
        void shouldThrowInsufficientBalanceExceptionWhenSourceAccountHasInsufficientBalance(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("1000.00");

            Account sourceAccount = Account.builder()
                    .currency(Currency.INR)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("500"))
                    .accountNumber(sourceAccountNumber)
                    .build();
            Account destinationAccount = Account.builder()
                    .currency(Currency.INR)
                    .balance(new BigDecimal("2500"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountNumber(destinationAccountNumber)
                    .build();


            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.of(sourceAccount));
            when(accountRepository.findByAccountNumber(destinationAccountNumber)).thenReturn(Optional.of(destinationAccount));

            InsufficientBalanceException exception = assertThrows(InsufficientBalanceException.class, () -> transactionBusinessValidator.validateTransfer(transferRequestDto));

            assertTrue(exception.getMessage().contains("Insufficient Funds"));
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
        @Test
        void shouldThrowMinimumBalanceExceptionWhenSourceAccountBalanceIsLessThanMinimumBalance(){
            String sourceAccountNumber = "ACC001";
            String destinationAccountNumber = "ACC002";
            BigDecimal transferAmount = new BigDecimal("4000.00");

            Account sourceAccount = Account.builder()
                    .currency(Currency.INR)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("5000"))
                    .accountNumber(sourceAccountNumber)
                    .build();
            Account destinationAccount = Account.builder()
                    .currency(Currency.INR)
                    .balance(new BigDecimal("4200"))
                    .accountType(AccountType.SAVINGS)
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountNumber(destinationAccountNumber)
                    .build();


            TransferRequestDto transferRequestDto = new TransferRequestDto();
            transferRequestDto.setSourceAccountNo(sourceAccountNumber);
            transferRequestDto.setDestinationAccountNo(destinationAccountNumber);
            transferRequestDto.setAmount(transferAmount);
            transferRequestDto.setRemarks("Transfer Business Validation Test");
            transferRequestDto.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber(sourceAccountNumber)).thenReturn(Optional.of(sourceAccount));
            when(accountRepository.findByAccountNumber(destinationAccountNumber)).thenReturn(Optional.of(destinationAccount));
            transactionProperties.getTransfer().getMinBalance().setSavings(new BigDecimal("2000"));

            MinimumBalanceException exception = assertThrows(MinimumBalanceException.class, () -> transactionBusinessValidator.validateTransfer(transferRequestDto));

            assertTrue(exception.getMessage().contains("minimum balance"));
            verify(accountRepository).findByAccountNumber(sourceAccountNumber);
        }
    }

    @Nested
    class AuthorizeAccountAccessTests {

        private Account accountOwnedBy(String username) {
            User user = new User();
            user.setUsername(username);
            Customer customer = new Customer();
            customer.setUser(user);
            return Account.builder()
                    .accountNumber("ACC001")
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("1000"))
                    .currency(Currency.INR)
                    .customer(customer)
                    .build();
        }

        @Test
        void shouldReturnAccountWhenCallerOwnsIt() {
            Account account = accountOwnedBy("owner");
            when(accountRepository.findByAccountNumber("ACC001")).thenReturn(Optional.of(account));

            Account result = transactionBusinessValidator.authorizeAccountAccess("ACC001", "owner", "withdraw from this account");

            assertSame(account, result);
        }

        @Test
        void shouldThrowAccessDeniedWithoutRevealingAnythingElseWhenCallerDoesNotOwnAccount() {
            // The account is FROZEN and empty: none of that may leak, because ownership is checked first.
            Account account = accountOwnedBy("owner");
            account.setAccountStatus(AccountStatus.FROZEN);
            account.setBalance(BigDecimal.ZERO);
            when(accountRepository.findByAccountNumber("ACC001")).thenReturn(Optional.of(account));

            AccessDeniedException exception = assertThrows(AccessDeniedException.class,
                    () -> transactionBusinessValidator.authorizeAccountAccess("ACC001", "intruder", "withdraw from this account"));

            assertEquals("You are not authorized to withdraw from this account", exception.getMessage());
        }

        @Test
        void shouldReturnNullWhenAccountDoesNotExistSoRegularValidationCanRecordTheFailure() {
            when(accountRepository.findByAccountNumber("MISSING")).thenReturn(Optional.empty());

            assertNull(transactionBusinessValidator.authorizeAccountAccess("MISSING", "anyone", "deposit into this account"));
        }
    }

    @Nested
    class TransferCurrencyTests {

        @Test
        void shouldRejectTransferBetweenAccountsWithDifferentCurrencies() {
            Account source = Account.builder()
                    .accountNumber("ACC001")
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("2000"))
                    .currency(Currency.INR)
                    .build();
            Account destination = Account.builder()
                    .accountNumber("ACC002")
                    .accountStatus(AccountStatus.ACTIVE)
                    .accountType(AccountType.SAVINGS)
                    .balance(new BigDecimal("4000"))
                    .currency(Currency.USD)
                    .build();

            TransferRequestDto request = new TransferRequestDto();
            request.setSourceAccountNo("ACC001");
            request.setDestinationAccountNo("ACC002");
            request.setAmount(new BigDecimal("100.00"));
            request.setRemarks("Cross currency");
            request.setChannel(Channel.UPI);

            when(accountRepository.findByAccountNumber("ACC001")).thenReturn(Optional.of(source));
            when(accountRepository.findByAccountNumber("ACC002")).thenReturn(Optional.of(destination));

            InvalidRequestException exception = assertThrows(InvalidRequestException.class,
                    () -> transactionBusinessValidator.validateTransfer(request));

            assertTrue(exception.getMessage().contains("different currencies"));
        }
    }

}
