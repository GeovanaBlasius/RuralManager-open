package br.com.ruralmanager.suporte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ClassificadorDeChamadoTest {

    @Test
    void assuntoDeSegurancaOuDadosESensivel() {
        assertThat(ClassificadorDeChamado.pareceSensivel("Minha conta foi invadida", "")).isTrue();
        assertThat(ClassificadorDeChamado.pareceSensivel("Ajuda", "acho que minha SENHA vazou")).isTrue();
        assertThat(ClassificadorDeChamado.pareceSensivel("Segurança", "vi dados de outro produtor")).isTrue();
        assertThat(ClassificadorDeChamado.pareceSensivel("Quero apagar meus dados", "LGPD")).isTrue();
        assertThat(ClassificadorDeChamado.pareceSensivel("Erro", "achei uma brecha de sql injection")).isTrue();
    }

    @Test
    void problemaComumNaoESensivel() {
        assertThat(ClassificadorDeChamado.pareceSensivel("Botão de salvar venda", "não salva o preço")).isFalse();
        assertThat(ClassificadorDeChamado.pareceSensivel("Gráfico", "queria ver a colheita por ano")).isFalse();
    }
}
