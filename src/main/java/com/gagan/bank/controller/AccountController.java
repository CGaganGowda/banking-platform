package com.gagan.bank.controller;

import com.gagan.bank.dto.AccountCreateRequestDto;
import com.gagan.bank.dto.AccountCreateResponseDto;
import com.gagan.bank.dto.AccountDto;
import com.gagan.bank.dto.AccountStatusUpdateDto;
import com.gagan.bank.exception.InvalidRequestException;
import com.gagan.bank.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@AllArgsConstructor
@RequestMapping("/api/v1/accounts")
@RestController
public class AccountController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "customerId", "accountNumber", "accountType", "accountStatus", "balance", "createdAt");

    private AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountCreateResponseDto> accountCreation(@RequestBody @Valid AccountCreateRequestDto accountCreateRequestDto,Authentication authentication) {
        AccountCreateResponseDto response = accountService.createAccount(accountCreateRequestDto,authentication);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("{accountNo}")
    public ResponseEntity<AccountDto> accountDetails(@PathVariable String accountNo, Authentication authentication){
        AccountDto response = accountService.getAccount(accountNo,authentication);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping()
    public ResponseEntity<Page<AccountDto>> allAccountsOfCustomer(
            @RequestParam Long customerId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be zero or greater") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 100, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = "customerId") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            Authentication authentication) {
        if (!ALLOWED_SORT_FIELDS.contains(sort)) {
            throw new InvalidRequestException("Sorting by field '" + sort + "' is not allowed");
        }
        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc")?Sort.Direction.DESC:Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        return new ResponseEntity<>(accountService.getAllAccounts(customerId,pageable,authentication),HttpStatus.OK);
    }

    @PatchMapping("status")
    public ResponseEntity<AccountDto> updateAccountStatus(@RequestBody @Valid AccountStatusUpdateDto accountStatusUpdateDto) {
        AccountDto response = accountService.updateAccountStatus(accountStatusUpdateDto);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PatchMapping("{accountNumber}/close")
    public ResponseEntity<Void> closeAccount(@PathVariable String accountNumber) {
        accountService.closeAccount(accountNumber);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

}
