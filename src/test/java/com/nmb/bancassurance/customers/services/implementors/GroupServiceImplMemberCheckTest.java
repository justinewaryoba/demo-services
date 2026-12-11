package com.nmb.bancassurance.customers.services.implementors;

import com.nmb.bancassurance.customers.components.GroupBaseComponent;
import com.nmb.bancassurance.customers.exceptions.InvalidArgumentException;
import com.nmb.bancassurance.customers.models.Customer;
import com.nmb.bancassurance.customers.repository.CustomerRepository;
import com.nmb.bancassurance.customers.repository.GroupMemberRepository;
import com.nmb.bancassurance.customers.repository.IdentificationRepository;
import com.nmb.bancassurance.customers.repository.PhoneNumberRepository;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GroupServiceImplMemberCheckTest {

    private GroupServiceImpl groupService;
    private PhoneNumberRepository phoneNumberRepository;
    private IdentificationRepository identificationRepository;

    @BeforeEach
    void setUp() {
        phoneNumberRepository = mock(PhoneNumberRepository.class);
        identificationRepository = mock(IdentificationRepository.class);
        GroupMemberRepository groupMemberRepository = mock(GroupMemberRepository.class);
        CustomerRepository customerRepository = mock(CustomerRepository.class);

        GroupBaseComponent component = mock(GroupBaseComponent.class);
        when(component.getBaseServiceComponent()).thenReturn(new BaseServiceComponent(null));
        when(component.getPhoneNumberRepository()).thenReturn(phoneNumberRepository);
        when(component.getIdentificationRepository()).thenReturn(identificationRepository);
        when(component.getGroupMemberRepository()).thenReturn(groupMemberRepository);
        when(component.getCustomerRepository()).thenReturn(customerRepository);

        groupService = new GroupServiceImpl(component, null, null);
    }

    @Test
    void findExistingMember_returnsEmpty_whenOnlyPhoneMatches() throws Exception {
        Customer owner = Customer.builder().firstName("John").lastName("Doe").build();
        when(phoneNumberRepository.findCustomerByNumber("255712345678"))
                .thenReturn(Optional.of(owner));

        @SuppressWarnings("unchecked")
        Optional<Customer> result = (Optional<Customer>) invokePrivate(
                "findExistingMember", new Class[]{String.class, String.class}, "255712345678", "");

        assertTrue(result.isEmpty());
    }

    @Test
    void findExistingMember_throwsConflict_whenPhoneAndIdBelongToDifferentCustomers() throws Exception {
        Customer phoneOwner = withId(Customer.builder().firstName("Zainab").lastName("Hamis").build(), 10L);
        Customer idOwner = withId(Customer.builder().firstName("John").lastName("Doe").build(), 1L);

        when(phoneNumberRepository.findCustomerByNumber("255712345678"))
                .thenReturn(Optional.of(phoneOwner));
        when(identificationRepository.findCustomerByIdNumber("19900101120000000001"))
                .thenReturn(Optional.of(idOwner));

        InvocationTargetException thrown = assertThrows(InvocationTargetException.class,
                () -> invokePrivate("findExistingMember", new Class[]{String.class, String.class},
                        "255712345678", "19900101120000000001"));

        assertInstanceOf(InvalidArgumentException.class, thrown.getCause());
    }

    @Test
    void findExistingMember_returnsEmpty_whenNothingMatches() throws Exception {
        when(phoneNumberRepository.findCustomerByNumber(anyString())).thenReturn(Optional.empty());
        when(identificationRepository.findCustomerByIdNumber(anyString())).thenReturn(Optional.empty());

        @SuppressWarnings("unchecked")
        Optional<Customer> result = (Optional<Customer>) invokePrivate(
                "findExistingMember", new Class[]{String.class, String.class}, "255700000000", "newId");

        assertTrue(result.isEmpty());
    }

    private Customer withId(Customer customer, Long id) throws Exception {
        Class<?> type = customer.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField("id");
                field.setAccessible(true);
                field.set(customer, id);
                return customer;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException("id");
    }

    private Object invokePrivate(String name, Class<?>[] parameterTypes, Object... args) throws Exception {
        Method method = GroupServiceImpl.class.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method.invoke(groupService, args);
    }
}
