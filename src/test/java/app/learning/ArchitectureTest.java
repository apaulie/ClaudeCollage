package app.learning;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;

/**
 * Checks the shape of the app: folders by feature, with strict layers inside each one.
 *
 * <ul>
 *   <li>A controller talks to services, never to a repository.
 *   <li>A repository is used only inside its own feature's package.
 *   <li>The FSRS scheduler is plain Java: no Spring and nothing else from the app.
 * </ul>
 */
class ArchitectureTest {

    private final JavaClasses appClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("app.learning");

    @Test
    void controllersNeverUseRepositories() {
        noClasses()
                .that()
                .areAnnotatedWith(Controller.class)
                .should()
                .dependOnClassesThat()
                .areAnnotatedWith(Repository.class)
                .check(appClasses);
    }

    @Test
    void repositoriesAreUsedOnlyInsideTheirOwnFeature() {
        classes()
                .that()
                .areAnnotatedWith(Repository.class)
                .should(beUsedOnlyFromTheirOwnPackage())
                .check(appClasses);
    }

    @Test
    void fsrsSchedulerIsPlainJava() {
        classes()
                .that()
                .resideInAPackage("app.learning.review.fsrs")
                .should()
                .onlyDependOnClassesThat()
                .resideInAnyPackage("java..", "app.learning.review.fsrs")
                .check(appClasses);
    }

    private static ArchCondition<JavaClass> beUsedOnlyFromTheirOwnPackage() {
        return new ArchCondition<>("be used only from their own feature's package") {

            @Override
            public void check(JavaClass repository, ConditionEvents events) {
                for (Dependency dependency : repository.getDirectDependenciesToSelf()) {
                    String userPackage = dependency.getOriginClass().getPackageName();
                    boolean usedFromOwnPackage = userPackage.equals(repository.getPackageName());

                    if (!usedFromOwnPackage) {
                        events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                    }
                }
            }
        };
    }
}
