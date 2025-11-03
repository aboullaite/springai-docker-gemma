package aboullaite.me;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DockerAiApplication {

    private static final Logger logger = LoggerFactory.getLogger(DockerAiApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(DockerAiApplication.class, args);
    }

    @Bean
    public CommandLineRunner printEnvironmentVariables() {
        return args -> {
            logger.info("=== Environment Variables ===");
            System.getenv().forEach((key, value) ->
                logger.info("{} = {}", key, value)
            );
            logger.info("=== End of Environment Variables ===");
        };
    }
}
