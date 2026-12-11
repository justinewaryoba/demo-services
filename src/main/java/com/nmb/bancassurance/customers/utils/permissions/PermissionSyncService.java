package com.nmb.bancassurance.customers.utils.permissions;

import com.nmb.bancassurance.shared.components.GenericPermissionSyncService;
import com.nmb.bancassurance.shared.interfaces.PermissionProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionSyncService {
    private final GenericPermissionSyncService genericPermissionSyncService;

    @Value("${app.config.kafka.topics.permissions}")
    private String permissionsTopic;

    @Value("${security.permissions.namespace}")
    private String permissionNamespace;

    public void publishPermissionsToKafka(){
        log.info("Preparing service permission definitions for Kafka publication");

        PermissionProvider[] providers = Arrays.stream(CustomerPermission.values())
                .map(p -> new EnvAwarePermissionProvider(p, permissionNamespace))
                .toArray(PermissionProvider[]::new);

        genericPermissionSyncService.syncPermissions(providers, permissionsTopic);
    }
}
