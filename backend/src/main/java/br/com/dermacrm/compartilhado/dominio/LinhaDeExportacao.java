package br.com.dermacrm.compartilhado.dominio;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Uma linha da exportação dos dados do titular (LGPD art. 18): chaves em ordem de declaração e valores nulos
 * preservados, para o JSON mostrar que o campo existe e está vazio. Enums e datas saem como texto pelo Jackson.
 */
public final class LinhaDeExportacao {

    private LinhaDeExportacao() {
    }

    /** Pares chave, valor, chave, valor... */
    public static Map<String, Object> de(Object... pares) {
        if (pares.length % 2 != 0) {
            throw new IllegalArgumentException("Informe pares de chave e valor");
        }
        Map<String, Object> linha = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            linha.put((String) pares[i], pares[i + 1]);
        }
        return linha;
    }
}
