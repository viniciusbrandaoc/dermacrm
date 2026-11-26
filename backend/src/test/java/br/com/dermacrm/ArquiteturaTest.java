package br.com.dermacrm;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Regras de camada dentro de cada módulo (o Spring Modulith cuida das regras entre módulos). */
@AnalyzeClasses(packages = "br.com.dermacrm", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule controllerNaoChamaRepository = noClasses()
            .that()
            .resideInAPackage("..controller..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..repository..")
            .because("controller fala com service; acesso a dados fica no service");

    @ArchTest
    static final ArchRule dominioNaoDependeDeWeb = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework.web..", "jakarta.servlet..", "..controller..")
            .because("o domínio não conhece HTTP")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controllersFicamNoPacoteController = classes()
            .that()
            .areAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
            .should()
            .resideInAPackage("..controller..");

    @ArchTest
    static final ArchRule repositoriesFicamNoPacoteRepository = classes()
            .that()
            .areAssignableTo(org.springframework.data.repository.Repository.class)
            .should()
            .resideInAPackage("..repository..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule semAcessoDiretoAoJdbcFora = noClasses()
            .that()
            .resideInAPackage("..controller..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework.jdbc..", "jakarta.persistence..")
            .because("controller não fala SQL nem usa API de persistência; entidade só passa pelo mapper MapStruct");

    @ArchTest
    static final ArchRule serviceNaoConheceController = noClasses()
            .that()
            .resideInAPackage("..service..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..controller..")
            .because("o service não conhece HTTP nem DTO de borda");

    @ArchTest
    static final ArchRule dominioNaoConheceServiceNemRepository = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..service..", "..repository..")
            .because("o domínio é o centro: as outras camadas dependem dele, nunca o contrário")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule repositorySoNoService = noClasses()
            .that()
            .resideOutsideOfPackages("..service..", "..repository..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..repository..")
            .because("acesso a dados passa sempre pelo service (regras e transação)");
}
