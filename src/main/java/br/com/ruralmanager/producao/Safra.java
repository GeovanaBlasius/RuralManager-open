package br.com.ruralmanager.producao;

import br.com.ruralmanager.comum.EntidadeAuditavel;
import br.com.ruralmanager.produtor.Produtor;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Safra: o periodo agricola de um produtor. Pode ser de um ano so (ex.: 2026, milho de verao ou
 * hortalicas) ou atravessar dois anos civis (ex.: 2026/2027, cebola plantada num ano e colhida no
 * outro). As duas formas podem existir lado a lado para o mesmo produtor.
 *
 * O nome ("Cebola 26/27") e livre e so serve para o produtor reconhecer a safra. O que vale para os
 * numeros sao as datas reais: a de plantio de cada cultura e a de cada colheita. O ano oficial de uma
 * colheita e o ano da data em que ela foi colhida, mesmo que a safra tenha comecado no ano anterior.
 */
@Entity
@Table(name = "safra")
public class Safra extends EntidadeAuditavel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produtor_id", nullable = false, updatable = false)
    private Produtor produtor;

    /** Dona da safra (V21): toda consulta filtra por ela. O produtor e o titular da propriedade. */
    @Column(name = "propriedade_id", nullable = false, updatable = false)
    private Long propriedadeId;

    @Column(name = "ano_inicio", nullable = false)
    private short anoInicio;

    @Column(name = "ano_fim", nullable = false)
    private short anoFim;

    @Size(max = 40)
    private String nome;

    @Size(max = 255)
    private String descricao;

    protected Safra() {
    }

    public Safra(Produtor produtor, Long propriedadeId, int anoInicio, int anoFim, String descricao) {
        this.produtor = produtor;
        this.propriedadeId = propriedadeId;
        definirPeriodo(anoInicio, anoFim);
        this.descricao = descricao;
    }

    /** Espelha o CHECK do banco: ano_fim e o mesmo ano ou o seguinte ao de inicio. */
    public final void definirPeriodo(int anoInicio, int anoFim) {
        if (anoInicio < 1900) {
            throw new IllegalArgumentException("O ano de início da safra deve ser 1900 ou posterior");
        }
        if (anoFim < anoInicio || anoFim > anoInicio + 1) {
            throw new IllegalArgumentException("O ano de fim deve ser o mesmo ano de início ou o seguinte");
        }
        this.anoInicio = (short) anoInicio;
        this.anoFim = (short) anoFim;
    }

    public Long getPropriedadeId() {
        return propriedadeId;
    }

    public String getRotulo() {
        return rotulo(nome, anoInicio, anoFim);
    }

    /** "2026" para safra de um ano so e "2026/2027" para a que atravessa o ano. */
    public static String rotulo(int anoInicio, int anoFim) {
        return anoInicio == anoFim ? String.valueOf(anoInicio) : anoInicio + "/" + anoFim;
    }

    /** O nome que o produtor deu, ou os anos quando ele nao deu nome. */
    public static String rotulo(String nome, int anoInicio, int anoFim) {
        return nome == null || nome.isBlank() ? rotulo(anoInicio, anoFim) : nome;
    }

    public String getNome() { return nome; }

    public void setNome(String nome) {
        this.nome = nome == null || nome.isBlank() ? null : nome.trim();
    }

    public Long getId() { return id; }
    public Produtor getProdutor() { return produtor; }
    public Long getProdutorId() { return produtor.getId(); }
    public int getAnoInicio() { return anoInicio; }
    public int getAnoFim() { return anoFim; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) {
        this.descricao = descricao == null || descricao.isBlank() ? null : descricao.trim();
    }

    @Override public boolean equals(Object o) {
        return this == o || (o instanceof Safra s && id != null && id.equals(s.id));
    }
    @Override public int hashCode() { return getClass().hashCode(); }
}
