package org.sgt.ai.backend.smartfinance.codegroupteste.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.text.Normalizer;
import java.util.Objects;

/**
 * Membro do portfolio. O cadastro NAO e feito diretamente pelos endpoints de
 * projeto; ele e provido pela API (mockada) de membros.
 */
@Entity
@Table(name = "members")
public class Member {

    /** Valor canonico da atribuicao que pode ser alocada em projetos. */
    public static final String ROLE_FUNCIONARIO = "funcionario";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    /** Atribuicao / cargo do membro (texto livre, ex.: "funcionario"). */
    @Column(nullable = false)
    private String attribution;

    protected Member() {
        // JPA
    }

    public Member(String name, String attribution) {
        this.name = name;
        this.attribution = attribution;
    }

    /**
     * Regra de negocio: apenas membros com atribuicao "funcionario" podem ser
     * alocados em projetos. Comparacao tolerante a acentos e caixa.
     */
    public boolean isFuncionario() {
        return ROLE_FUNCIONARIO.equals(normalize(this.attribution));
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String stripped = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return stripped.toLowerCase();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAttribution() {
        return attribution;
    }

    public void setAttribution(String attribution) {
        this.attribution = attribution;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Member member)) {
            return false;
        }
        return id != null && id.equals(member.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
