package org.sgt.ai.backend.smartfinance.codegroupteste.config;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
import org.sgt.ai.backend.smartfinance.codegroupteste.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/**
 * Popula a base com alguns membros de exemplo na primeira execucao, para
 * facilitar a exploracao da API pelo avaliador.
 *
 * Desativado no perfil "test" para nao interferir nos testes.
 */
@Configuration
@Profile("!test")
public class DataSeeder {

    @Bean
    CommandLineRunner seedMembers(MemberRepository memberRepository) {
        return args -> {
            if (memberRepository.count() > 0) {
                return;
            }
            memberRepository.saveAll(List.of(
                    new Member("Ana Figueiredo", "funcionario"),
                    new Member("Bruno Carvalho", "funcionario"),
                    new Member("Carla Mendes", "funcionario"),
                    new Member("Diego Tavares", "funcionario"),
                    new Member("Eduardo Lima", "funcionario"),
                    new Member("Fernanda Rocha", "funcionario"),
                    new Member("Gustavo Pereira", "funcionario"),
                    new Member("Helena Santos", "funcionario"),
                    new Member("Igor Nascimento", "funcionario"),
                    new Member("Julia Ramos", "funcionario"),
                    new Member("Marcos Antunes", "terceirizado"),
                    new Member("Patricia Vidal", "consultor")
            ));
        };
    }
}
