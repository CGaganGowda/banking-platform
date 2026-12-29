package com.gagan.bank.configuration;

import com.gagan.bank.enums.AccountType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Setter
@Getter
@ConfigurationProperties(prefix = "bank.validation.transaction")
@Configuration
public class TransactionProperties {

    private Deposit deposit = new Deposit();
    private Withdrawal withdrawal = new Withdrawal();
    private Transfer transfer = new Transfer();
    private Remarks remarks = new Remarks();
    private Limits limits = new Limits();

    @Getter @Setter
    public static class Deposit {
        private BigDecimal maxAmount;
    }

    @Getter @Setter
    public static class Withdrawal {
        private BigDecimal maxAmount;
        private MinBalance minBalance = new MinBalance();
    }

    @Getter @Setter
    public static class MinBalance {
        private BigDecimal current;
        private BigDecimal savings;
        private BigDecimal fixedDeposit;
    }

    @Getter @Setter
    public static class Transfer {
        private BigDecimal maxAmount;
        private MinBalance minBalance = new MinBalance();
    }

    @Getter @Setter
    public static class Remarks {
        private Integer maxLength;
    }

    @Getter @Setter
    public static class Limits {
        private BigDecimal current;
        private BigDecimal savings;
        private BigDecimal fixedDeposit;
    }

    public BigDecimal getLimit(AccountType accountType) {
        return switch (accountType) {
            case SAVINGS -> limits.getSavings();
            case CURRENT -> limits.getCurrent();
            case FIXED_DEPOSIT -> limits.getFixedDeposit();
        };
    }

    public BigDecimal getWithdrawalMinBalance(AccountType accountType) {
        return switch (accountType) {
            case SAVINGS -> withdrawal.getMinBalance().getSavings();
            case CURRENT -> withdrawal.getMinBalance().getCurrent();
            case FIXED_DEPOSIT -> withdrawal.getMinBalance().getFixedDeposit();
        };
    }

    public BigDecimal getTransferMinBalance(AccountType accountType) {
        return switch (accountType) {
            case SAVINGS -> transfer.getMinBalance().getSavings();
            case CURRENT -> transfer.getMinBalance().getCurrent();
            case FIXED_DEPOSIT -> transfer.getMinBalance().getFixedDeposit();
        };
    }

}
