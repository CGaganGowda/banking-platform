package com.gagan.bank.service.generator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.security.SecureRandom;

@RequiredArgsConstructor
@Service
public class TransactionReferenceGenerator {

    private static final String PREFIX = "TXN";
    private static final int RANDOM_LENGTH = 8;

    private static final char[] CHAR_POOL =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                    .toCharArray();

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMdd");


    public String generateReferenceNumber() {

        StringBuilder random = new StringBuilder(RANDOM_LENGTH);

        for (int i = 0; i < RANDOM_LENGTH; i++) {
            random.append(
                    CHAR_POOL[RANDOM.nextInt(CHAR_POOL.length)]
            );
        }

        return PREFIX
                + LocalDate.now().format(DATE_FORMATTER)
                + random;
    }
}
