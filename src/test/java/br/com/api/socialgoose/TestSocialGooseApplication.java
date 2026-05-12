package br.com.api.socialgoose;

import org.springframework.boot.SpringApplication;

public class TestSocialGooseApplication {

    public static void main(String[] args) {
        SpringApplication.from(SocialGooseApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
