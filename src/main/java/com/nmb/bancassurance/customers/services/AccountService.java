package com.nmb.bancassurance.customers.services;

import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Customer;

import java.util.List;
import java.util.Optional;

public interface AccountService {
    Account save(Account account);
    void deleteAccount(Account account);
    void saveAll(List<Account> accounts);
    List<Account> fetchCustomerAccounts(Long customerId);
    Optional<Account> findByAccountNumber(String accountNumber);
    Account createCustomerAccount(Customer customer, Account account);
    Optional<Account> fetchCustomerAccountById(Long customerId, Long accountId);
}
