package com.gagan.bank.resolver;

import com.gagan.bank.exception.TransactionNotFoundException;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.repository.TransactionRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class OriginalTransactionResolver {

    private TransactionRepository transactionRepository;

    public Transaction getOriginalTransaction(String referenceNumber){
        return transactionRepository.findByReferenceNumber(referenceNumber).orElseThrow(
                () -> new TransactionNotFoundException("Transaction not found with reference no: "+referenceNumber)
        );
    }
}
