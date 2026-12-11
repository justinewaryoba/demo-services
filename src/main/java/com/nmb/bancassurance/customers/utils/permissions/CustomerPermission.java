package com.nmb.bancassurance.customers.utils.permissions;

import com.nmb.bancassurance.shared.interfaces.PermissionProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static com.nmb.bancassurance.customers.utils.permissions.PermissionValues.*;

@Getter
@RequiredArgsConstructor
public enum CustomerPermission implements PermissionProvider {
    CREATE_CUSTOMER_PERMISSION(CREATE_CUSTOMER_MAKER, "BA - Customers Onboarding - Maker"),
    CREATE_CUSTOMER_CHECKER_PERMISSION(CREATE_CUSTOMER_CHECKER, "BA - Customers Onboarding - Checker"),
    READ_CUSTOMERS_LIST_PERMISSION(VIEW_CUSTOMERS_LIST, "BA - View Customers"),
    UPDATE_CUSTOMER_PERMISSION(UPDATE_CUSTOMER_MAKER, "BA - Update Customer Details - Maker"),
    UPDATE_CUSTOMER_CHECKER_PERMISSION(UPDATE_CUSTOMER_CHECKER, "BA - Update Customer Details - Checker"),
    DEACTIVATE_CUSTOMER_PERMISSION(DEACTIVATE_CUSTOMER_MAKER, "BA - Deactivate Customer - Maker"),
    DEACTIVATE_CUSTOMER_CHECKER_PERMISSION(DEACTIVATE_CUSTOMER_CHECKER, "BA - Deactivate Customer - Checker"),
    ACTIVATE_CUSTOMER_CHECKER_PERMISSION(ACTIVATE_CUSTOMER_CHECKER, "BA - Activate Customer - Checker"),
    ACTIVATE_CUSTOMER_PERMISSION(ACTIVATE_CUSTOMER_MAKER, "BA - Activate Customer - Maker"),
    VIEW_INSURERS_PERMISSION(VIEW_INSURERS, "BA - View Insurers"),
    CREATE_INSURER_PERMISSION(CREATE_INSURER_MAKER, "BA - Create Insurer - Maker"),
    CREATE_INSURER_CHECKER_PERMISSION(CREATE_INSURER_CHECKER, "BA - Create Insurer - Checker"),
    UPDATE_INSURER_PERMISSION(UPDATE_INSURER_MAKER, "BA - Update Insurer - Maker"),
    UPDATE_INSURER_CHECKER_PERMISSION(UPDATE_INSURER_CHECKER, "BA - Update Insurer - Checker"),
    ACTIVATE_INSURER_PERMISSION(ACTIVATE_INSURER, "BA - Activate Insurer"),
    DEACTIVATE_INSURER_PERMISSION(DEACTIVATE_INSURER, "BA - Deactivate Insurer"),
    ADD_INSURER_ACCOUNT_PERMISSION(ADD_INSURER_ACCOUNT, "BA - Add Insurer Account"),
    UPDATE_INSURER_ACCOUNT_MAKER_PERMISSION(UPDATE_INSURER_ACCOUNT_MAKER, "BA - Update Insurer Account - Maker"),
    UPDATE_INSURER_ACCOUNT_CHECKER_PERMISSION(UPDATE_INSURER_ACCOUNT_CHECKER, "BA - Update Insurer Account - Checker"),
    DELETE_CUSTOMER_ACCOUNT_PERMISSION(DELETE_CUSTOMER_ACCOUNT, "BA - Delete Customer Account"),
    CREATE_NMB_ACCOUNT_PERMISSION(CREATE_NMB_ACCOUNT, "BA - Create NMB Account"),
    UPDATE_NMB_ACCOUNT_MAKER_PERMISSION(UPDATE_NMB_ACCOUNT_MAKER, "BA - NMB Account Update - Maker"),
    UPDATE_NMB_ACCOUNT_CHECKER_PERMISSION(UPDATE_NMB_ACCOUNT_CHECKER, "BA - NMB Account Update - Checker"),
    DELETE_NMB_ACCOUNT_PERMISSION(DELETE_NMB_ACCOUNT, "BA - Delete NMB Account"),
    MANAGE_BRANCHES_PERMISSION(MANAGE_BRANCHES, "BA - Manage Branches");

    private final String value;
    private final String name;

    @Override
    public String getFeature() {
        return "customers";
    }

    @Override
    public String getService() {
        return "CUSTOMERS";
    }
}
