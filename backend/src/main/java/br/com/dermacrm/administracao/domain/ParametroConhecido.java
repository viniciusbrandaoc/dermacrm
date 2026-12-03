package br.com.dermacrm.administracao.domain;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Predicate;

/** Parâmetros que a clínica pode configurar, com padrão e validação. Chave fora desta lista é 404. */
public enum ParametroConhecido {
    AGENDA_DURACAO_PADRAO_MINUTOS("agenda.duracao-padrao-minutos", "30", "Duração padrão de uma consulta",
            v -> inteiroEntre(v, 5, 240)), AGENDA_LEMBRETES_HORAS("agenda.lembretes-horas", "24,2",
                    "Horas antes do atendimento para enviar lembretes",
                    ParametroConhecido::horasValidas), AGENDA_INICIO_EXPEDIENTE("agenda.inicio-expediente",
                            "08:00", "Início do expediente",
                            v -> v.matches("^([01]\\d|2[0-3]):[0-5]\\d$")), AGENDA_FIM_EXPEDIENTE(
                                    "agenda.fim-expediente", "19:00", "Fim do expediente",
                                    v -> v.matches("^([01]\\d|2[0-3]):[0-5]\\d$")), CRM_NPS_DIAS_APOS_ATENDIMENTO(
                                            "crm.nps-dias-apos-atendimento", "2",
                                            "Dias após o atendimento para pedir NPS",
                                            v -> inteiroEntre(v, 0, 30));

    private final String chave;
    private final String padrao;
    private final String descricao;
    private final Predicate<String> valido;

    ParametroConhecido(String chave, String padrao, String descricao, Predicate<String> valido) {
        this.chave = chave;
        this.padrao = padrao;
        this.descricao = descricao;
        this.valido = valido;
    }

    public static Optional<ParametroConhecido> porChave(String chave) {
        return Arrays.stream(values()).filter(p -> p.chave.equals(chave)).findFirst();
    }

    public String chave() {
        return chave;
    }

    public String padrao() {
        return padrao;
    }

    public String descricao() {
        return descricao;
    }

    public boolean aceita(String valor) {
        return valor != null && valido.test(valor);
    }

    /** Lista de horas separadas por vírgula, cada uma de 1 a 168 (uma semana). */
    private static boolean horasValidas(String v) {
        return v.matches("^\\d{1,3}(,\\d{1,3})*$") && java.util.Arrays.stream(v.split(",")).mapToInt(
                Integer::parseInt).allMatch(h -> h >= 1 && h <= 168);
    }

    private static boolean inteiroEntre(String v, int min, int max) {
        try {
            int n = Integer.parseInt(v);
            return n >= min && n <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
