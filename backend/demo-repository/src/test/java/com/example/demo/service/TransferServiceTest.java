package com.example.demo.service;

import com.example.demo.model.Account;
import com.example.demo.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferServiceTest {

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    private Long senderId;
    private Long receiverId;

    @BeforeEach
    void setUp() {
        accountRepository.deleteAll();
        Account sender = accountRepository.save(new Account("ACC-001", new BigDecimal("10000.00")));
        Account receiver = accountRepository.save(new Account("ACC-002", new BigDecimal("2000.00")));
        senderId = sender.getId();
        receiverId = receiver.getId();
    }

    @Test
    void shouldIncreaseReceiverBalanceAfterTransfer() {
        transferService.transfer(senderId, receiverId, new BigDecimal("5000.00"));
        Account receiver = accountRepository.findById(receiverId).orElseThrow();
        assertEquals(new BigDecimal("7000.00"), receiver.getBalance());
    }

    @Test
    void shouldThrowExceptionForInsufficientFunds() {
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transfer(senderId, receiverId, new BigDecimal("15000.00"))
        );
    }
}
