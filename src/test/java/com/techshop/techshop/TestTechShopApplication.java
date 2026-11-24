package com.techshop.techshop;

import org.springframework.boot.SpringApplication;

public class TestTechShopApplication {

	public static void main(String[] args) {
		SpringApplication.from(TechShopApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
