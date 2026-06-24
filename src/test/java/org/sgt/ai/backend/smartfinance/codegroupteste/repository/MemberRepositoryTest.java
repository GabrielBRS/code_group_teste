//package org.sgt.ai.backend.smartfinance.codegroupteste.repository;
//
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
//import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
//import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
//import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
//import org.testcontainers.containers.PostgreSQLContainer;
//import org.testcontainers.junit.jupiter.Container;
//import org.testcontainers.junit.jupiter.Testcontainers;
//
//import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;
//
//import java.util.Optional;
//
//import static org.assertj.core.api.Assertions.assertThat;
//
///**
// * Slice de integracao de {@link MemberRepository}.
// *
// * Justificativa: o repositorio nao declara queries proprias (so estende
// * JpaRepository), entao um teste unitario com Mockito seria tautologico
// * (validaria o mock, nao a aplicacao). O valor real esta em subir um JPA/
// * Hibernate de verdade contra Postgres e exercitar o mapeamento da entidade
// * {@link Member} + o CRUD herdado. A cobertura do JaCoCo aqui recai sobre a
// * ENTIDADE (construtor/acessores), nao sobre a interface (sem bytecode).
// *
// * Banco real via Testcontainers para fidelidade de dialeto e para rodar as
// * migrations Flyway exatamente como em producao. Requer Docker em execucao.
// *
// * Pacotes de teste no padrao Spring Boot 4 (modularizado):
// *   - @DataJpaTest            -> org.springframework.boot.data.jpa.test.autoconfigure
// *   - TestEntityManager       -> org.springframework.boot.jpa.test.autoconfigure
// *   - @AutoConfigureTestDatabase -> org.springframework.boot.jdbc.test.autoconfigure
// *
// * Asserts deliberadamente RELATIVOS (deltas), para nao quebrarem caso o seed
// * repetivel (R__seed_dev_data.sql) popule a tabela antes do teste.
// */
//@DataJpaTest
//@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
//@Testcontainers
//@DisplayName("MemberRepository :: slice @DataJpaTest (Postgres/Testcontainers)")
//class MemberRepositoryTest {
//
//    // AJUSTE a tag para casar com a versao do seu docker-compose.yml.
//    @Container
//    @ServiceConnection
//    static final PostgreSQLContainer<?> POSTGRES =
//            new PostgreSQLContainer<>("postgres:16-alpine");
//
//    @Autowired
//    private MemberRepository repository;
//
//    @Autowired
//    private TestEntityManager entityManager;
//
//    @Test
//    @DisplayName("persiste e recupera por id atraves do repositorio")
//    void deveSalvarERecuperarPorId() {
//        Long id = entityManager.persistAndGetId(novoMembro("Alan Turing"), Long.class);
//        entityManager.flush();
//        entityManager.clear(); // limpa o cache de 1o nivel: forca releitura do banco
//
//        Optional<Member> encontrado = repository.findById(id);
//
//        assertThat(encontrado).isPresent();
//        assertThat(repository.existsById(id)).isTrue();
//    }
//
//    @Test
//    @DisplayName("count() reflete as insercoes (delta independente do estado inicial)")
//    void deveRefletirInsercoesNaContagem() {
//        long antes = repository.count();
//
//        entityManager.persistAndFlush(novoMembro("Grace Hopper"));
//        entityManager.persistAndFlush(novoMembro("Edsger Dijkstra"));
//        entityManager.flush();
//
//        assertThat(repository.count()).isEqualTo(antes + 2);
//        assertThat(repository.findAll()).hasSizeGreaterThanOrEqualTo(2);
//    }
//
//    @Test
//    @DisplayName("deleteById() remove o registro persistido")
//    void deveRemoverPorId() {
//        Long id = entityManager.persistAndGetId(novoMembro("Ada Lovelace"), Long.class);
//        entityManager.flush();
//        assertThat(repository.existsById(id)).isTrue();
//
//        repository.deleteById(id);
//        entityManager.flush();
//        entityManager.clear();
//
//        assertThat(repository.findById(id)).isEmpty();
//    }
//
//    /**
//     * Fabrica de um Member valido.
//     *
//     * AJUSTE conforme a entidade real. Alternativas comuns:
//     *   return new Member(nome, "DEVELOPER");
//     *   Member m = new Member(); m.setNome(nome); m.setAtribuicao("DEVELOPER"); return m;
//     *
//     * Se a atribuicao for um enum, troque a String pelo valor do enum.
//     */
//    private Member novoMembro(String nome) {
//        return new Member(nome, "DEVELOPER");
//    }
//}