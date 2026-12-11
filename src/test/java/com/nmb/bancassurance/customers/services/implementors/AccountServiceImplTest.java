package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountServiceImpl accountService;

    private Customer customer;
    private Account account;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        customer.setId(1L);
        customer.setFirstName("Test");
        customer.setLastName("User");

        account = new Account();
        account.setId(1L);
        account.setAccountNumber("123456789");
        account.setAccountType(AccountType.PERSONAL);
        account.setCustomer(customer);
    }

    @Test
    void fetchCustomerAccounts_shouldReturnListOfAccounts_whenAccountsExist() {
        when(accountRepository.findAllCustomerAccounts(anyLong())).thenReturn(Collections.singletonList(account));

        List<Account> result = accountService.fetchCustomerAccounts(customer.getId());

        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
        assertEquals(account.getAccountNumber(), result.get(0).getAccountNumber());
        verify(accountRepository).findAllCustomerAccounts(customer.getId());
    }

    @Test
    void fetchCustomerAccounts_shouldReturnEmptyList_whenNoAccountsExist() {
        when(accountRepository.findAllCustomerAccounts(anyLong())).thenReturn(Collections.emptyList());

        List<Account> result = accountService.fetchCustomerAccounts(customer.getId());

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(accountRepository).findAllCustomerAccounts(customer.getId());
    }

    @Test
    void fetchCustomerAccountById_shouldReturnAccount_whenAccountExists() {
        when(accountRepository.findCustomerAccountById(anyLong(), anyLong())).thenReturn(Optional.of(account));

        Optional<Account> result = accountService.fetchCustomerAccountById(customer.getId(), account.getId());

        assertTrue(result.isPresent());
        assertEquals(account.getAccountNumber(), result.get().getAccountNumber());
        verify(accountRepository).findCustomerAccountById(customer.getId(), account.getId());
    }

    @Test
    void fetchCustomerAccountById_shouldReturnEmptyOptional_whenAccountDoesNotExist() {
        when(accountRepository.findCustomerAccountById(anyLong(), anyLong())).thenReturn(Optional.empty());

        Optional<Account> result = accountService.fetchCustomerAccountById(customer.getId(), 2L);

        assertFalse(result.isPresent());
        verify(accountRepository).findCustomerAccountById(customer.getId(), 2L);
    }

    @Test
    void createCustomerAccount_shouldCreateAndReturnAccount_whenAccountDoesNotExist() {
        when(accountRepository.findByAccountNumber(any(String.class))).thenReturn(null);
        when(accountRepository.save(any(Account.class))).thenReturn(account);

        Account newAccount = new Account();
        newAccount.setAccountNumber("123456789");
        newAccount.setAccountType(AccountType.JOINT);

        Account result = accountService.createCustomerAccount(customer, newAccount);

        assertNotNull(result);
        assertEquals(newAccount.getAccountNumber(), result.getAccountNumber());
        assertEquals(customer, result.getCustomer());
        verify(accountRepository).findByAccountNumber(newAccount.getAccountNumber());
        verify(accountRepository).save(newAccount);
    }

    @Test
    void createCustomerAccount_shouldReturnNull_whenAccountAlreadyExists() {
        Account existingAccount = new Account();
        existingAccount.setAccountNumber("123456789");

        when(accountRepository.findByAccountNumber(any(String.class))).thenReturn(existingAccount);

        Account newAccount = new Account();
        newAccount.setAccountNumber("123456789");

        Account result = accountService.createCustomerAccount(customer, newAccount);

        assertNull(result);
        verify(accountRepository).findByAccountNumber(newAccount.getAccountNumber());
    }
}