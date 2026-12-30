package com.zad.codepred;

import org.springframework.boot.SpringApplication;

public class TestCodepredApplication {

	public static void main(String[] args) {
		SpringApplication.from(CodepredApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
