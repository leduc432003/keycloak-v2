package com.microservices.walletservice.service;

import com.microservices.walletservice.context.RequestContext;
import com.microservices.walletservice.context.RequestContextHolder;
import com.microservices.walletservice.entity.Wallet;
import com.microservices.walletservice.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class WalletService {
    private final WalletRepository walletRepository;

    public Wallet getMyWallet() {
        RequestContext ctx = RequestContextHolder.get();
        return walletRepository.findById(ctx.getUserId())
                .orElseGet(() -> createNewWallet(ctx.getUserId()));
    }

    @Transactional
    public Wallet topUp(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new RuntimeException("Amount must be > 0");
        Wallet wallet = getMyWallet();
        wallet.setBalance(wallet.getBalance().add(amount));
        return walletRepository.save(wallet);
    }

    @Transactional
    public Wallet withdraw(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new RuntimeException("Amount must be > 0");
        Wallet wallet = getMyWallet();
        if (wallet.getBalance().compareTo(amount) < 0) throw new RuntimeException("Insufficient balance");
        wallet.setBalance(wallet.getBalance().subtract(amount));
        return walletRepository.save(wallet);
    }

    @Transactional
    public void transfer(String toUserId, BigDecimal amount) {
        if (getMyWallet().getUserId().equals(toUserId)) throw new RuntimeException("Cannot transfer to yourself");
        Wallet senderWallet = withdraw(amount);
        
        Wallet receiverWallet = walletRepository.findById(toUserId)
                .orElseGet(() -> createNewWallet(toUserId));
        receiverWallet.setBalance(receiverWallet.getBalance().add(amount));
        walletRepository.save(receiverWallet);
    }

    private Wallet createNewWallet(String userId) {
        Wallet wallet = new Wallet();
        wallet.setUserId(userId);
        wallet.setBalance(BigDecimal.ZERO);
        return walletRepository.save(wallet);
    }
}
