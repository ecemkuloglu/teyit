package com.teyit.account;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Demo arayüzünde müşteri seçmek için borç kayıtlarının listesi. Sadece kimlik ve isim döner;
 * borç ve kimlik bilgileri konuşma içinde, kimlik doğrulandıktan sonra görünür.
 */
@RestController
class AccountController {

    private final DebtAccountRepository accounts;

    AccountController(DebtAccountRepository accounts) {
        this.accounts = accounts;
    }

    record AccountView(Long id, String customerName) {
    }

    @GetMapping("/accounts")
    List<AccountView> list() {
        return accounts.findAll().stream()
                .map(a -> new AccountView(a.getId(), a.getCustomerName()))
                .toList();
    }
}
