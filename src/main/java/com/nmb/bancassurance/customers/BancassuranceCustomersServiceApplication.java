package com.nmb.bancassurance.customers;

import com.nmb.bancassurance.securitylibrary.annotations.EnableBancassuranceSecurity;
import com.nmb.bancassurance.shared.components.BaseServiceComponent;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootApplication
@RequiredArgsConstructor
@EnableBancassuranceSecurity
public class BancassuranceCustomersServiceApplication {
	private final KafkaTemplate<String, String> kafkaTemplate;

	public static void main(String[] args) {
		SpringApplication.run(BancassuranceCustomersServiceApplication.class, args);
	}

	@Bean
	protected BaseServiceComponent baseServiceComponent() {
		return BaseServiceComponent.builder()
				.kafkaTemplate(kafkaTemplate)
				.build();
	}
}
