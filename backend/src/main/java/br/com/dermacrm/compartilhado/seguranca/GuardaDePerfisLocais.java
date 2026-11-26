package br.com.dermacrm.compartilhado.seguranca;

import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Os perfis local e demo trazem chaves e usuários públicos (só dados fictícios). Num ambiente marcado
 * como homologação ou produção (DERMACRM_AMBIENTE), a aplicação se recusa a subir com eles.
 */
@Configuration(proxyBeanMethods = false)
@Profile({"local", "demo"})
class GuardaDePerfisLocais {

    static final Set<String> PERMITIDOS = Set.of("", "local", "demo", "desenvolvimento");

    GuardaDePerfisLocais(@Value("${dermacrm.ambiente:}") String ambiente) {
        verificar(ambiente);
    }

    static void verificar(String ambiente) {
        if (!PERMITIDOS.contains(ambiente.trim().toLowerCase())) {
            throw new IllegalStateException("Perfis local e demo são proibidos no ambiente '" + ambiente
                    + "': eles usam chaves e senhas públicas.");
        }
    }
}
