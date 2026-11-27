package br.com.dermacrm.compartilhado.seguranca;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Tenant (clínica) usado pelo Hibernate para filtrar tudo. Regra: negar por padrão. Sem usuário
 * autenticado e sem contexto explícito, o tenant é {@link #NINGUEM}, que não enxerga linha nenhuma.
 * Operações de sistema (login, seed, tarefas agendadas) pedem acesso amplo de forma explícita.
 */
public final class ContextoDeTenant {

    /** Enxerga todas as clínicas. Só por {@link #comoSistema}. */
    public static final UUID RAIZ = new UUID(0L, 0L);

    /** Não enxerga nada. Padrão quando não há usuário. */
    public static final UUID NINGUEM = new UUID(0L, 1L);

    private static final ThreadLocal<UUID> EXPLICITO = new ThreadLocal<>();

    private ContextoDeTenant() {
    }

    public static UUID atual() {
        UUID explicito = EXPLICITO.get();
        if (explicito != null) {
            return explicito;
        }
        return UsuarioAtual.talvez().map(UsuarioAtual::clinicaId).orElse(NINGUEM);
    }

    /** Executa com acesso a todas as clínicas. Abra a transação dentro do bloco. */
    public static <T> T comoSistema(Supplier<T> bloco) {
        return com(RAIZ, bloco);
    }

    /** Executa como uma clínica específica (tarefas agendadas por clínica, seed). */
    public static <T> T comoClinica(UUID clinicaId, Supplier<T> bloco) {
        return com(clinicaId, bloco);
    }

    private static <T> T com(UUID tenant, Supplier<T> bloco) {
        UUID anterior = EXPLICITO.get();
        EXPLICITO.set(tenant);
        try {
            return bloco.get();
        } finally {
            if (anterior == null) {
                EXPLICITO.remove();
            } else {
                EXPLICITO.set(anterior);
            }
        }
    }
}
