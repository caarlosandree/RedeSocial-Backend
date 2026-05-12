package br.com.api.socialgoose;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration;

@SpringBootApplication(exclude = { DataRedisRepositoriesAutoConfiguration.class })
public class SocialGooseApplication {

    public static void main(String[] args) {
        SpringApplication.run(SocialGooseApplication.class, args);
    }

}
