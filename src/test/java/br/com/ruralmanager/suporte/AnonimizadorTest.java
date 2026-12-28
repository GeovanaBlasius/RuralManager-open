package br.com.ruralmanager.suporte;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class AnonimizadorTest {

    @Test
    void tiraContatoDocumentosENumeros() {
        String t = Anonimizador.limpar("""
                Meu e-mail é joao.silva@gmail.com e o zap (47) 99123-4567, ou 47991234567.
                CPF 529.982.247-25, CNPJ 12.345.678/0001-90, CEP 89186-000, conta 0012345-6.
                Veja https://exemplo.com/minha-foto?id=1 e fale com @fulano.""", List.of());
        assertThat(t).doesNotContain("joao.silva", "99123", "47991234567", "529.982", "12.345.678",
                "89186", "0012345", "exemplo.com");
        assertThat(t).contains("[e-mail removido]", "[telefone removido]", "[documento removido]",
                "[CEP removido]", "[link removido]");
        assertThat(t).doesNotContain("@fulano").contains("@\u200bfulano");
    }

    @Test
    void tiraONomeDeQuemEscreveuMasMantemOResto() {
        String t = Anonimizador.limpar("Oi, aqui é o João Carlos da Silva. A tela de vendas não salva o preço da caixa.",
                List.of("João Carlos da Silva", "Sítio Boa Vista"));
        assertThat(t).doesNotContain("João", "Carlos", "Silva");
        assertThat(t).contains("A tela de vendas não salva o preço da caixa.");
        // Palavras comuns de um nome ("da", "Sítio") nao somem do texto.
        assertThat(Anonimizador.limpar("Meu sítio não abre", List.of("Sítio Boa Vista"))).contains("sítio");
    }

    @Test
    void textoVazioFicaVazio() {
        assertThat(Anonimizador.limpar(null, null)).isEmpty();
        assertThat(Anonimizador.limpar("  ", List.of("x"))).isEmpty();
    }

    @Test
    void mantemNumerosCurtosComoQuantidadesEDatas() {
        String t = Anonimizador.limpar("Lancei 120 caixas em 03/12 e o total ficou R$ 4.500,00.", List.of());
        assertThat(t).contains("120 caixas", "03/12", "4.500,00");
    }
}
