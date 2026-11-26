package br.com.dermacrm.compartilhado.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sensor: todo método de endpoint declara {@code @PreAuthorize}. Esquecer a anotação faz o build
 * falhar antes de chegar ao revisor.
 */
class EndpointsProtegidosTest {

    @Test
    void todoEndpointTemPreAuthorize() {
        var classes = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("br.com.dermacrm");
        List<String> semAnotacao = classes.stream()
                .filter(c -> c.isAnnotatedWith(RestController.class))
                .flatMap(c -> c.getMethods().stream())
                .filter(EndpointsProtegidosTest::ehEndpoint)
                .filter(m -> !m.isAnnotatedWith(PreAuthorize.class))
                .map(JavaMethod::getFullName)
                .filter(n -> !n.contains(".sistema.controller.")) // informações públicas do sistema
                .toList();
        assertThat(semAnotacao).as("Endpoints sem @PreAuthorize").isEmpty();
    }

    private static boolean ehEndpoint(JavaMethod m) {
        return m.getAnnotations().stream().anyMatch(a -> a.getRawType().isAnnotatedWith(RequestMapping.class) || a
                .getRawType().isEquivalentTo(RequestMapping.class));
    }
}
