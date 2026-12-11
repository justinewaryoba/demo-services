package com.nmb.bancassurance.customers.utils.permissions;

import com.nmb.bancassurance.shared.interfaces.PermissionProvider;

public record EnvAwarePermissionProvider(PermissionProvider delegate, String env) implements PermissionProvider {

    @Override
    public String getValue() {
        String value = delegate.getValue();
        if (value == null)
            return null;
        // Only replace the explicit placeholder token
        return value.replace("<@>", env);
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public String getFeature() {
        return delegate.getFeature();
    }

    @Override
    public String getService() {
        return delegate.getService();
    }
}
