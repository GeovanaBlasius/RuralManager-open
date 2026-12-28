package br.com.ruralmanager.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MascaraTest {

    @Test
    void escondeOEmailMasDeixaODominio() {
        assertThat(Mascara.email("maria.silva@exemplo.com")).isEqualTo("m***@exemplo.com");
    }

    @Test
    void naoQuebraComValorEstranho() {
        assertThat(Mascara.email(null)).isEqualTo("(vazio)");
        assertThat(Mascara.email("semarroba")).isEqualTo("***");
        assertThat(Mascara.email("@x.com")).isEqualTo("***");
    }
}
