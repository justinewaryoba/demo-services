package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.GroupBaseComponent;
import com.nmb.bancassurance.customers.components.NmbAccountDetailsService;
import com.nmb.bancassurance.customers.dtos.AccountDto;
import com.nmb.bancassurance.customers.dtos.response.NmbAccountResponse;
import com.nmb.bancassurance.customers.exceptions.ResourceNotFoundException;
import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.customers.repository.AccountRepository;
import com.nmb.bancassurance.customers.repository.GroupRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import com.nmb.bancassurance.shared.dtos.APIResponder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class GroupServiceImplAccountRefreshTest {
    private static final Long GROUP_ID = 10L;
    private static final Long ACCOUNT_ID = 20L;

    private AccountRepository accountRepository;
    private GroupRepository groupRepository;
    private NmbAccountDetailsService nmbAccountDetailsService;
    private GroupServiceImpl groupService;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        groupRepository = mock(GroupRepository.class);
        nmbAccountDetailsService = mock(NmbAccountDetailsService.class);

        GroupBaseComponent component = new GroupBaseComponent(
                null,
                nmbAccountDetailsService,
                groupRepository,
                null,
                accountRepository,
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
                null
        );

        groupService = new GroupServiceImpl(component, null, null);
    }

    @Test
    void refreshGroupAccount_updatesAccountFromNmb() {
        Group group = Group.builder().id(GROUP_ID).name("Group One").build();
        Account account = Account.builder()
                .id(ACCOUNT_ID)
                .group(group)
                .accountNumber(" 100200300 ")
                .accountHolderName("Old Holder")
                .build();
        NmbAccountResponse.NmbCustomerData nmbAccount = NmbAccountResponse.NmbCustomerData.builder()
                .accountNumber("100200300")
                .branchCode("001")
                .accountClass("SAVINGS")
                .firstName("Group")
                .middleName("Account")
                .lastName("Holder")
                .build();

        when(groupRepository.findByGroupId(GROUP_ID)).thenReturn(Optional.of(group));
        when(accountRepository.findGroupAccountById(GROUP_ID, ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(nmbAccountDetailsService.getAccountDetailsRequest("100200300")).thenReturn(nmbAccount);
        when(accountRepository.save(account)).thenReturn(account);

        APIResponder<AccountDto> response = groupService.refreshGroupAccount(GROUP_ID, ACCOUNT_ID);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("100200300", account.getAccountNumber());
        assertEquals("001", account.getBranchCode());
        assertEquals("NMB", account.getBankName());
        assertEquals("SAVINGS", account.getAccountClass());
        assertEquals("Group Account Holder", account.getAccountHolderName());
        verify(accountRepository).save(account);
    }

    @Test
    void refreshGroupAccount_returnsNotFound_whenNmbCannotFindAccount() {
        Group group = Group.builder().id(GROUP_ID).name("Group One").build();
        Account account = Account.builder()
                .id(ACCOUNT_ID)
                .group(group)
                .accountNumber("100200300")
                .build();

        when(groupRepository.findByGroupId(GROUP_ID)).thenReturn(Optional.of(group));
        when(accountRepository.findGroupAccountById(GROUP_ID, ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(nmbAccountDetailsService.getAccountDetailsRequest("100200300"))
                .thenThrow(new ResourceNotFoundException("Account not found"));

        APIResponder<AccountDto> response = groupService.refreshGroupAccount(GROUP_ID, ACCOUNT_ID);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(accountRepository, never()).save(any());
    }
}
