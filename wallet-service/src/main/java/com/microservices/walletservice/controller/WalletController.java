package com.microservices.walletservice.controller;

import com.microservices.walletservice.common.BaseResponse;
import com.microservices.walletservice.dto.TopUpRequest;
import com.microservices.walletservice.dto.TransferRequest;
import com.microservices.walletservice.entity.Wallet;
import com.microservices.walletservice.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/me")
    public ResponseEntity<BaseResponse<Wallet>> getMyWallet() {
        return ResponseEntity.ok(BaseResponse.success(walletService.getMyWallet()));
    }

    @PostMapping("/topup")
    public ResponseEntity<BaseResponse<Wallet>> topUp(@RequestBody TopUpRequest request) {
        return ResponseEntity.ok(BaseResponse.success(walletService.topUp(request.getAmount())));
    }

    @PostMapping("/withdraw")
    public ResponseEntity<BaseResponse<Wallet>> withdraw(@RequestBody TopUpRequest request) {
        return ResponseEntity.ok(BaseResponse.success(walletService.withdraw(request.getAmount())));
    }

    @PostMapping("/transfer")
    public ResponseEntity<BaseResponse<Void>> transfer(@RequestBody TransferRequest request) {
        walletService.transfer(request.getToUserId(), request.getAmount());
        return ResponseEntity.ok(BaseResponse.success("Transfer successful", null));
    }
}
