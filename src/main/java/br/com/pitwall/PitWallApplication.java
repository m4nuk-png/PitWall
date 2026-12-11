package br.com.pitwall;

import br.com.pitwall.config.ArquivoEnv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Ponto de entrada da PitWall API. */
@SpringBootApplication
public class PitWallApplication {

    public static void main(String[] args) {
        ArquivoEnv.carregar(); // lê o .env (terminal ou IntelliJ) antes de o Spring iniciar
        SpringApplication.run(PitWallApplication.class, args);
    }
}
