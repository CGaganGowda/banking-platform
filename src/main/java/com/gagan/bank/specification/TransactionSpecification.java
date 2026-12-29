package com.gagan.bank.specification;

import com.gagan.bank.enums.TransactionStatus;
import com.gagan.bank.enums.TransactionType;
import com.gagan.bank.model.Account;
import com.gagan.bank.model.Customer;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.model.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@NoArgsConstructor
public final class TransactionSpecification {

    public static Specification<Transaction> hasAccount(String accountNumber) {
        return (root, query, cb) -> {
            Join<Transaction, Account> sourceAccount = root.join("sourceAccount", JoinType.LEFT);
            Join<Transaction, Account> destinationAccount = root.join("destinationAccount", JoinType.LEFT);

            return cb.or(
                    cb.equal(sourceAccount.get("accountNumber"), accountNumber),
                    cb.equal(destinationAccount.get("accountNumber"), accountNumber)
            );
        };
    }

    public static Specification<Transaction> hasCustomer(Long customerId){

        return (root, query, cb) -> {
            Join<Transaction, Account> sourceAccount = root.join("sourceAccount", JoinType.LEFT);
            Join<Transaction, Account> destinationAccount = root.join("destinationAccount", JoinType.LEFT);

            return cb.or(
                    cb.equal(sourceAccount.get("customer").get("id"),customerId),
                    cb.equal(destinationAccount.get("customer").get("id"),customerId)
            );
        };
    }

    public static Specification<Transaction> hasCustomerUsername(String username) {

        return (root, query, cb) -> {
            Join<Transaction, Account> sourceAccount = root.join("sourceAccount", JoinType.LEFT);
            Join<Transaction, Account> destinationAccount = root.join("destinationAccount", JoinType.LEFT);
            Join<Account, Customer> sourceCustomer = sourceAccount.join("customer", JoinType.LEFT);
            Join<Account, Customer> destinationCustomer = destinationAccount.join("customer", JoinType.LEFT);
            Join<Customer, User> sourceUser = sourceCustomer.join("user", JoinType.LEFT);
            Join<Customer, User> destinationUser = destinationCustomer.join("user", JoinType.LEFT);
            return cb.or(
                    cb.equal(sourceUser.get("username"), username),
                    cb.equal(destinationUser.get("username"), username));
        };
    }

    public static Specification<Transaction> hasType(TransactionType transactionType){
        return (root, query, cb) -> cb.equal(root.get("transactionType"), transactionType);
    }

    public static Specification<Transaction> hasStatus(TransactionStatus transactionStatus){
        return (root, query, cb) -> cb.equal(root.get("transactionStatus"), transactionStatus);
    }

    public static Specification<Transaction> createdFrom(LocalDateTime fromDate) {
        return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate);
    }

    public static Specification<Transaction> createdUntil(LocalDateTime toDate) {
        return (root, query, cb) ->
                cb.lessThanOrEqualTo(root.get("createdAt"), toDate);
    }


    public static Specification<Transaction> amountGreaterThanOrEqualTo(BigDecimal minAmount){
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("amount"), minAmount);
    }

    public static Specification<Transaction> amountLessThanOrEqualTo(BigDecimal maxAmount){
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("amount"), maxAmount);
    }
}
