package br.com.dermacrm;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Sensor de arquitetura: falha o build se um módulo usar tipo interno de outro, se houver ciclo
 * entre módulos ou se faltar algum dos módulos do documento de arquitetura.
 */
class ModularidadeTest {

    static final ApplicationModules MODULOS = ApplicationModules.of(DermaCrmApplication.class);

    @Test
    void fronteirasDosModulosSaoRespeitadas() {
        MODULOS.verify();
    }

    @Test
    void existemOsModulosDoDocumento() {
        var nomes = MODULOS.stream().map(m -> m.getIdentifier().toString()).toList();
        org.assertj.core.api.Assertions.assertThat(nomes)
                .contains(
                        "pacientes",
                        "agenda",
                        "prontuario",
                        "procedimentos",
                        "relacionamento",
                        "financeiro",
                        "administracao",
                        "notificacoes",
                        "compartilhado");
    }

    @Test
    void geraDocumentacaoDosModulos() {
        new Documenter(MODULOS).writeModulesAsPlantUml().writeIndividualModulesAsPlantUml();
    }
}
