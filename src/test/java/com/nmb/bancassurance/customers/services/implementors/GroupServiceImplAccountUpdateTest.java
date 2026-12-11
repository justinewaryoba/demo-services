package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.GroupBaseComponent;
import com.nmb.bancassurance.customers.dtos.request.AccountRequestDto;
import com.nmb.bancassurance.customers.enumeration.AccountType;
import com.nmb.bancassurance.customers.enumeration.CurrencyType;
import com.nmb.bancassurance.customers.models.Account;
import com.nmb.bancassurance.customers.models.Group;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GroupServiceImplAccountUpdateTest {
    private GroupServiceImpl groupService;

    @BeforeEach
    void setUp() {
        GroupBaseComponent component = new GroupBaseComponent(
                null,
                null,
                null,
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
                null
        );

        groupService = new GroupServiceImpl(component, null, null);
    }

    @Test
    void applyGroupAccountFields_preservesOptionalValues_whenRequestOmitsThem() throws Exception {
        Group group = Group.builder()
                .name("Group One")
                .build();

        Account account = Account.builder()
                .accountNumber("100200300")
                .accountType(AccountType.JOINT)
                .currencyType(CurrencyType.TZS)
                .accountClass("OLDCLASS")
                .bankName("NMB BANK")
                .accountHolderName("Old Holder")
                .group(group)
                .build();

        AccountRequestDto request = AccountRequestDto.builder()
                .accountNumber(" 300200100 ")
                .accountType(AccountType.PERSONAL)
                .currency(CurrencyType.USD)
                .accountClass(" ")
                .bankName(null)
                .accountHolderName("")
                .build();

        invokeApplyGroupAccountFields(group, account, request);

        assertEquals("300200100", account.getAccountNumber());
        assertEquals(AccountType.PERSONAL, account.getAccountType());
        assertEquals(CurrencyType.USD, account.getCurrencyType());
        assertEquals("OLDCLASS", account.getAccountClass());
        assertEquals("NMB BANK", account.getBankName());
        assertEquals("Group One", account.getAccountHolderName());
    }

    private void invokeApplyGroupAccountFields(Group group,
                                               Account account,
                                               AccountRequestDto request) throws Exception {
        Method method = GroupServiceImpl.class.getDeclaredMethod(
                "applyGroupAccountFields",
                Group.class,
                Account.class,
                AccountRequestDto.class
        );
        method.setAccessible(true);
        method.invoke(groupService, group, account, request);
    }
}
