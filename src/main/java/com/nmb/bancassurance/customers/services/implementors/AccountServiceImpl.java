package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.AccountRepository;
import com.nmb.bancassurance.customers.services.AccountService;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.services.implementors.BaseServiceImplementor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class AccountServiceImpl extends BaseServiceImplementor implements AccountService {
    private final AccountRepository accountRepository;

    public AccountServiceImpl(BaseServiceComponent baseServiceComponent, AccountRepository accountRepository) {
        super(baseServiceComponent);
        this.accountRepository = accountRepository;
    }

    @Override
    public Account save(@NonNull Account account) {
        return accountRepository.save(account);
    }

    @Override
    public void deleteAccount(Account account) {
        accountRepository.delete(account);
    }

    @Override
    public void saveAll(List<Account> accounts) {
        accountRepository.saveAll(accounts);
    }

    @Override
    public List<Account> fetchCustomerAccounts(Long customerId) {
        return accountRepository.findAllCustomerAccounts(customerId);
    }

    @Override
    public Optional<Account> fetchCustomerAccountById(Long customerId, Long accountId) {
        return accountRepository.findCustomerAccountById(customerId, accountId);
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        return Optional.ofNullable(accountRepository.findByAccountNumber(accountNumber));
    }

    @Override
    public Account createCustomerAccount(Customer customer, @NonNull Account account) {
        Account existingAccount = accountRepository.findByAccountNumber(account.getAccountNumber());
        if(existingAccount == null) {
            account.setCustomer(customer);
            return accountRepository.save(account);
        }
        return null;
    }
}
