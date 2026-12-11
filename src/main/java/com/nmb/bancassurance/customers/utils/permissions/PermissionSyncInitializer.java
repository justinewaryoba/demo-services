package com.nmb.bancassurance.customers.utils.permissions;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionSyncInitializer implements ApplicationListener<ApplicationReadyEvent> {
    private final PermissionSyncService permissionSyncService;

    @Value("${app.config.sync.permissions.enabled}")
    private boolean syncEnabled;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
       var application = event.getSpringApplication();
         if (!syncEnabled) {
              log.info("Permission publication is disabled; skipping Kafka publication");
              return;
         }
       log.info("Application {} is ready; publishing service permission definitions to Kafka", application.getMainApplicationClass().getSimpleName());
       permissionSyncService.publishPermissionsToKafka();
    }
}
