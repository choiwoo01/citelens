package com.citelens.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import java.util.ArrayList;
import java.util.List;

@AnalyzeClasses(packages = "com.citelens", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureFitnessTest {

    private static final List<String> BUSINESS_FEATURES = List.of(
            "paper", "filterassist", "dependencytree", "lens", "ingestion", "analysisjob"
    );

    @ArchTest
    static final ArchRule domainMustBePureJava =
            classes().that().resideInAPackage("..domain..")
                    .should().onlyDependOnClassesThat()
                    .resideInAnyPackage("java..", "com.citelens..domain..");

    @ArchTest
    static final ArchRule noFieldAutowired =
            noFields().should().beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired");

    @ArchTest
    static final ArchRule noLombokDataOrSetter =
            noClasses().should().beAnnotatedWith("lombok.Data")
                    .orShould().beAnnotatedWith("lombok.Setter");

    @ArchTest
    static final ArchRule applicationMustNotDependOnAdapters =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat().resideInAPackage("..adapter..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule adapterInMustNotDependOnAdapterOutOrService =
            noClasses().that().resideInAPackage("..adapter.in..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..adapter.out..", "..application.service..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule adapterOutMustNotDependOnAdapterInOrService =
            noClasses().that().resideInAPackage("..adapter.out..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..adapter.in..", "..application.service..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule noTransactionalClassesInDomainOrAdapterIn =
            noClasses().that().resideInAnyPackage("..domain..", "..adapter.in..")
                    .should().beAnnotatedWith("org.springframework.transaction.annotation.Transactional")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule noTransactionalMethodsInDomainOrAdapterIn =
            noMethods().that().areDeclaredInClassesThat().resideInAnyPackage("..domain..", "..adapter.in..")
                    .should().beAnnotatedWith("org.springframework.transaction.annotation.Transactional")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule noH2DatabaseAllowed =
            noClasses().should().dependOnClassesThat().resideInAPackage("org.h2..")
                    .allowEmptyShould(true);

    @ArchTest
    void noCrossFeatureInternalAccess(JavaClasses importedClasses) {
        for (String source : BUSINESS_FEATURES) {
            List<String> forbidden = new ArrayList<>();
            for (String target : BUSINESS_FEATURES) {
                if (target.equals(source)) {
                    continue;
                }
                forbidden.add("com.citelens." + target + ".adapter..");
                forbidden.add("com.citelens." + target + ".application.service..");
                forbidden.add("com.citelens." + target + ".application.port.out..");
            }
            noClasses().that().resideInAPackage("com.citelens." + source + "..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(forbidden.toArray(String[]::new))
                    .allowEmptyShould(true)
                    .check(importedClasses);
        }
    }
}
