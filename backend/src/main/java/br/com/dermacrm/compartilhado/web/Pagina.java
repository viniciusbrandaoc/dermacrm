package br.com.dermacrm.compartilhado.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Resposta paginada padrão da API. */
public record Pagina<T>(List<T> itens, int pagina, int tamanho, long total) {

    public static <E, T> Pagina<T> de(Page<E> page, Function<E, T> mapa) {
        return new Pagina<>(page.getContent().stream().map(mapa).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements());
    }
}
