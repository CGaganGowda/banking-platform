package com.gagan.bank.service;

import com.gagan.bank.dto.RefundRequestDto;
import com.gagan.bank.dto.ReversalRequestDto;
import com.gagan.bank.dto.TransactionResponseDto;
import com.gagan.bank.dto.TransactionValidationContext;
import com.gagan.bank.factory.CompensationTransactionFactory;
import com.gagan.bank.model.Transaction;
import com.gagan.bank.persistence.RollbackFailureHandler;
import com.gagan.bank.persistence.TransactionPersistenceService;
import com.gagan.bank.resolver.OriginalTransactionResolver;
import com.gagan.bank.validation.business.CompensationBusinessValidator;
import com.gagan.bank.validation.technical.TechnicalValidationService;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@AllArgsConstructor
@Service
public class CompensationServiceImpl implements CompensationService{

    private final TechnicalValidationService technicalValidationService;
    private final OriginalTransactionResolver originalTransactionResolver;
    private final CompensationBusinessValidator compensationBusinessValidator;
    private final CompensationTransactionFactory compensationTransactionFactory;
    private final TransactionPersistenceService transactionPersistenceService;
    private final AccountService accountService;
    private final ModelMapper modelMapper;

    @Transactional
    @Override
    public TransactionResponseDto refund(RefundRequestDto refundRequestDto) {
        technicalValidationService.validateRefund(refundRequestDto);
        Transaction original = originalTransactionResolver.getOriginalTransaction(refundRequestDto.getOriginalTransactionNo());
        TransactionValidationContext context = compensationBusinessValidator.validateRefund(original);
        Transaction compensationTransaction = compensationTransactionFactory.createRefund(original, refundRequestDto);
        Transaction transaction = transactionPersistenceService.createPending(compensationTransaction);
        RollbackFailureHandler.register(transaction, transactionPersistenceService);

        try {
            accountService.refund(context);
            Transaction successFull = transactionPersistenceService.markCompensationSuccess(transaction.getTransactionId());
            return modelMapper.map(successFull, TransactionResponseDto.class);
        } catch (RuntimeException e) {
            transactionPersistenceService.markFailed(transaction.getTransactionId(), e);
            throw e;
        }
    }

    @Transactional
    @Override
    public TransactionResponseDto reversal(ReversalRequestDto reversalRequestDto) {
        technicalValidationService.validateReversal(reversalRequestDto);
        Transaction original =  originalTransactionResolver.getOriginalTransaction(reversalRequestDto.getOriginalTransactionNo());
        TransactionValidationContext context = compensationBusinessValidator.validateReversal(original);
        Transaction compensationTransaction = compensationTransactionFactory.createReversal(original, reversalRequestDto);
        Transaction transaction = transactionPersistenceService.createPending(compensationTransaction);
        RollbackFailureHandler.register(transaction, transactionPersistenceService);
        try {
            accountService.reversal(context);
            Transaction success = transactionPersistenceService.markCompensationSuccess(transaction.getTransactionId());
            return modelMapper.map(success, TransactionResponseDto.class);
        }catch (RuntimeException e){
            transactionPersistenceService.markFailed(transaction.getTransactionId(), e);
            throw e;
        }
    }
}
