package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.CustomerBaseComponent;
import com.nmb.bancassurance.customers.dtos.CustomerDTO;
import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.PhoneNumberRepository;
import com.nmb.bancassurance.customers.services.AccountService;
import com.nmb.bancassurance.customers.repository.NmbCustomerLookupRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

class CustomerServiceImplementorAccountUpdateTest {
    private TestAccountService accountService;
    private CustomerServiceImplementor customerService;

    @BeforeEach
    void setUp() {
        accountService = new TestAccountService();
        CustomerBaseComponent component = new CustomerBaseComponent(
                null,
                accountService,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new BaseServiceComponent(null),
                null,
                null,
                null,
                mock(PhoneNumberRepository.class),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        customerService = new CustomerServiceImplementor(
                component,
                mock(NmbCustomerLookupRepository.class));
    }

    @Test
    void updateAccount_preservesExistingOptionalValues_whenRequestOmitsThem() throws Exception {
        Customer customer = Customer.builder()
                .firstName("Jane")
                .middleName("Mary")
                .lastName("Doe")
                .build();

        Account account = Account.builder()
                .accountNumber("100200300")
                .accountType(AccountType.PERSONAL)
                .currencyType(CurrencyType.TZS)
                .accountClass("OLDCLASS")
                .bankName("NMB BANK")
                .accountHolderName("Old Holder")
                .customer(customer)
                .build();

        AccountRequestDto request = AccountRequestDto.builder()
                .accountNumber(" 300200100 ")
                .accountType(AccountType.JOINT)
                .currency(CurrencyType.USD)
                .accountClass(" ")
                .bankName(null)
                .accountHolderName("")
                .build();

        invokeUpdateAccount(account, request, customer, "300200100");

        assertEquals("300200100", account.getAccountNumber());
        assertEquals(AccountType.JOINT, account.getAccountType());
        assertEquals(CurrencyType.USD, account.getCurrencyType());
        assertEquals("OLDCLASS", account.getAccountClass());
        assertEquals("NMB BANK", account.getBankName());
        assertEquals("Jane Mary Doe", account.getAccountHolderName());
        assertSame(account, accountService.savedAccount);
    }

    @Test
    void toNmbCustomerDto_usesPersistedPrimaryPhone() throws Exception {
        Customer customer = Customer.builder()
                .id(42L)
                .firstName("Jane")
                .lastName("Doe")
                .build();
        CustomerDTO dto = invokeToNmbCustomerDto(customer, "255712345678");

        assertEquals("+255712345678", dto.getPrimaryPhone());
    }

    private void invokeUpdateAccount(Account account,
                                     AccountRequestDto request,
                                     Customer customer,
                                     String accountNumber) throws Exception {
        Method method = CustomerServiceImplementor.class.getDeclaredMethod(
                "updateAccount",
                Account.class,
                AccountRequestDto.class,
                Customer.class,
                String.class
        );
        method.setAccessible(true);
        method.invoke(customerService, account, request, customer, accountNumber);
    }

    private CustomerDTO invokeToNmbCustomerDto(
            Customer customer,
            String primaryPhone) throws Exception {
        Method method = CustomerServiceImplementor.class.getDeclaredMethod(
                "toNmbCustomerDto",
                Customer.class,
                String.class
        );
        method.setAccessible(true);
        return (CustomerDTO) method.invoke(customerService, customer, primaryPhone);
    }

    private static class TestAccountService implements AccountService {
        private Account savedAccount;

        @Override
        public Account save(Account account) {
            savedAccount = account;
            return account;
        }

        @Override
        public void deleteAccount(Account account) {
            throw new UnsupportedOperationException("deleteAccount is not supported by this test fake");
        }

        @Override
        public void saveAll(List<Account> accounts) {
            throw new UnsupportedOperationException("saveAll is not supported by this test fake");
        }

        @Override
        public List<Account> fetchCustomerAccounts(Long customerId) {
            return List.of();
        }

        @Override
        public Optional<Account> fetchCustomerAccountById(Long customerId, Long accountId) {
            return Optional.empty();
        }

        @Override
        public Optional<Account> findByAccountNumber(String accountNumber) {
            return Optional.empty();
        }

        @Override
        public Account createCustomerAccount(Customer customer, Account account) {
            return account;
        }
    }
}
