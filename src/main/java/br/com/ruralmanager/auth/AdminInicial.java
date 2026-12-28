package br.com.ruralmanager.auth;

import br.com.ruralmanager.usuario.PerfilUsuario;
import br.com.ruralmanager.usuario.Usuario;
import br.com.ruralmanager.usuario.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador (RM_ADMIN_EMAIL e RM_ADMIN_SENHA) e a conta de suporte
 * (RM_SUPORTE_EMAIL e RM_SUPORTE_SENHA), cada um so quando as duas variaveis estao definidas.
 * Nao existe senha padrao: sem as variaveis, ninguem nasce.
 */
@Component
public class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String email;
    private final String senha;
    private final String emailSuporte;
    private final String senhaSuporte;

    public AdminInicial(UsuarioRepository usuarios, PasswordEncoder encoder,
                        @Value("${RM_ADMIN_EMAIL:}") String email,
                        @Value("${RM_ADMIN_SENHA:}") String senha,
                        @Value("${RM_SUPORTE_EMAIL:}") String emailSuporte,
                        @Value("${RM_SUPORTE_SENHA:}") String senhaSuporte) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.email = email;
        this.senha = senha;
        this.emailSuporte = emailSuporte;
        this.senhaSuporte = senhaSuporte;
    }

    @Override
    public void run(ApplicationArguments args) {
        criar("Administrador", email, senha, PerfilUsuario.ADMIN, "RM_ADMIN_SENHA");
        criar("Suporte", emailSuporte, senhaSuporte, PerfilUsuario.SUPORTE, "RM_SUPORTE_SENHA");
    }

    private void criar(String nome, String email, String senha, PerfilUsuario perfil, String variavel) {
        if (email.isBlank() || senha.isBlank()) {
            return;
        }
        if (senha.length() < 12) {
            log.warn("{} tem menos de 12 caracteres; usuario {} nao criado.", variavel, perfil);
            return;
        }
        if (usuarios.existsByEmailIgnoreCase(email)) {
            return;
        }
        usuarios.save(new Usuario(nome, email.trim().toLowerCase(java.util.Locale.ROOT), encoder.encode(senha), perfil, null));
        log.info("Usuario inicial {} criado.", perfil);
    }
}
