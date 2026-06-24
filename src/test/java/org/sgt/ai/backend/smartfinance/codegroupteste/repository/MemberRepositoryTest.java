package org.sgt.ai.backend.smartfinance.codegroupteste.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import org.sgt.ai.backend.smartfinance.codegroupteste.domain.Member;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice de {@link MemberRepository}.
 *
 * Por que NAO e Mockito puro: o repositorio nao tem metodos proprios (so
 * estende JpaRepository). Um teste unitario teria de mockar a propria classe
 * sob teste -> tautologico. O caminho correto e o slice @DataJpaTest, que sobe
 * um JPA/Hibernate real e exercita o CRUD herdado + o mapeamento da entidade
 * {@link Member} contra o schema real.
 *
 * Banco: H2 em MODE=PostgreSQL via perfil "test" (application-test.yml). O
 * Flyway aplica o V1__init_schema.sql e o Hibernate valida o mapeamento contra
 * ele (ddl-auto=validate). @AutoConfigureTestDatabase(NONE) impede o @DataJpaTest
 * de trocar esse datasource por um embedded generico.
 *
 * Pacotes de teste no padrao Spring Boot 4 (modularizado):
 *   - @DataJpaTest               -> org.springframework.boot.data.jpa.test.autoconfigure
 *   - TestEntityManager          -> org.springframework.boot.jpa.test.autoconfigure
 *   - @AutoConfigureTestDatabase -> org.springframework.boot.jdbc.test.autoconfigure
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("MemberRepository :: slice @DataJpaTest (H2/Postgres + Flyway V1)")
class MemberRepositoryTest {

    @Autowired
    private MemberRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("persiste e recupera por id atraves do repositorio")
    void deveSalvarERecuperarPorId() {
        Long id = entityManager.persistAndGetId(novoMembro("Alan Turing"), Long.class);
        entityManager.flush();
        entityManager.clear(); // limpa o cache de 1o nivel: forca releitura do banco

        Optional<Member> encontrado = repository.findById(id);

        assertThat(encontrado).isPresent();
        assertThat(repository.existsById(id)).isTrue();
    }

    @Test
    @DisplayName("count() reflete as insercoes (delta independente do estado inicial)")
    void deveRefletirInsercoesNaContagem() {
        long antes = repository.count();

        entityManager.persistAndFlush(novoMembro("Grace Hopper"));
        entityManager.persistAndFlush(novoMembro("Edsger Dijkstra"));
        entityManager.flush();

        assertThat(repository.count()).isEqualTo(antes + 2);
        assertThat(repository.findAll()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    @DisplayName("deleteById() remove o registro persistido")
    void deveRemoverPorId() {
        Long id = entityManager.persistAndGetId(novoMembro("Ada Lovelace"), Long.class);
        entityManager.flush();
        assertThat(repository.existsById(id)).isTrue();

        repository.deleteById(id);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findById(id)).isEmpty();
    }

    /**
     * Fabrica de um Member valido.
     *
     * AJUSTE conforme a entidade real. Alternativas comuns:
     *   return new Member(nome, "DEVELOPER");
     *   Member m = new Member(); m.setNome(nome); m.setAtribuicao("DEVELOPER"); return m;
     *
     * Se a atribuicao for um enum, troque a String pelo valor do enum.
     */
    private Member novoMembro(String nome) {
        return new Member(nome, "DEVELOPER");
    }
}