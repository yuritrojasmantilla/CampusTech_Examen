package cp.campus.campusTechHub.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration // le dice a Spring que ahí se definen objetos.
public class PasswordConfig {
    @Bean // hace que Spring cree el BCryptPasswordEncoder una sola vez y lo entregue a quien lo pida.
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }
}
