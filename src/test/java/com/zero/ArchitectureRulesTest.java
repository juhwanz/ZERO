package com.zero;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** docs/conventions.md 중 코드로 강제할 수 있는 규칙. 실패 메시지의 이유를 읽고 고친다. */
class ArchitectureRulesTest {

    private static final JavaClasses MAIN = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.zero");

    @Test
    void 현재_시각은_주입받은_Clock에서만_가져온다() {
        noClasses()
                .should()
                .callMethod(LocalDateTime.class, "now")
                .orShould()
                .callMethod(LocalDate.class, "now")
                .orShould()
                .callMethod(Instant.class, "now")
                .orShould()
                .callMethod(OffsetDateTime.class, "now")
                .orShould()
                .callMethod(ZonedDateTime.class, "now")
                .because("시각은 주입받은 Clock에서 가져와야 테스트로 고정할 수 있다 (ADR-002, ADR-008). now(clock)을 쓴다")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 시각_필드는_OffsetDateTime만_쓴다() {
        noFields()
                .should()
                .haveRawType(Instant.class)
                .orShould()
                .haveRawType(LocalDateTime.class)
                .orShould()
                .haveRawType(ZonedDateTime.class)
                .because("시각은 OffsetDateTime 하나로 통일한다 (docs/conventions.md 3장)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 매퍼는_Mapper_어노테이션으로_등록한다() {
        classes()
                .that()
                .resideInAPackage("..infrastructure..")
                .and()
                .haveSimpleNameEndingWith("Mapper")
                .should()
                .beAnnotatedWith(Mapper.class)
                .because("매퍼 등록 방식은 @Mapper 하나로 통일한다 (docs/conventions.md 6장)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void Lombok을_쓰지_않는다() {
        noClasses()
                .should()
                .dependOnClassesThat()
                .resideInAPackage("lombok..")
                .because("record와 생성자로 충분하다 (docs/conventions.md 3장)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 필드_주입을_쓰지_않는다() {
        noFields()
                .should()
                .beAnnotatedWith(Autowired.class)
                .because("생성자 주입만 쓴다 (docs/conventions.md)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 트랜잭션은_application_계층에만_건다() {
        methods()
                .that()
                .areAnnotatedWith(Transactional.class)
                .should()
                .beDeclaredInClassesThat()
                .resideInAPackage("..application..")
                .because("트랜잭션 경계는 application 서비스가 정한다 (ADR-002)")
                .allowEmptyShould(true)
                .check(MAIN);
        noClasses()
                .that()
                .resideOutsideOfPackage("..application..")
                .should()
                .beAnnotatedWith(Transactional.class)
                .because("트랜잭션 경계는 application 서비스가 정한다 (ADR-002)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 실수형_필드를_쓰지_않는다() {
        noFields()
                .should()
                .haveRawType(double.class)
                .orShould()
                .haveRawType(float.class)
                .orShould()
                .haveRawType(Double.class)
                .orShould()
                .haveRawType(Float.class)
                .because("금액은 long(원 단위)으로 다룬다 (ADR-010)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 도메인_계층은_스프링과_MyBatis에_의존하지_않는다() {
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "org.apache.ibatis..", "org.mybatis..")
                .because("도메인 규칙은 DB·프레임워크 없이 테스트할 수 있는 순수 객체에 둔다 (ADR-002)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 매퍼_XML은_문자열_치환_없이_바인딩만_쓴다() throws IOException {
        Path mapperDir = Path.of("src/main/resources/mapper");
        if (!Files.exists(mapperDir)) {
            return;
        }
        try (Stream<Path> files = Files.walk(mapperDir)) {
            List<Path> violations = files.filter(p -> p.toString().endsWith(".xml"))
                    .filter(ArchitectureRulesTest::containsStringSubstitution)
                    .toList();
            assertThat(violations)
                    .as("${}는 SQL 인젝션 위험이 있다. #{}로 바인딩한다 (docs/conventions.md)")
                    .isEmpty();
        }
    }

    private static boolean containsStringSubstitution(Path file) {
        try {
            return Files.readString(file).contains("${");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
