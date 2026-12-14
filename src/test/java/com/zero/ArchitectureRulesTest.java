package com.zero;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.codeUnits;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.domain.properties.HasSourceCodeLocation;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.zero.common.time.ClockConfig;
import com.zero.common.time.ServiceTime;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** docs/conventions.md 중 코드로 강제할 수 있는 규칙. 실패 메시지의 이유를 읽고 고친다. */
class ArchitectureRulesTest {

    private static final JavaClasses MAIN = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.zero");

    private static final Path MAPPER_DIR = Path.of("src/main/resources/mapper");
    private static final Pattern NAMESPACE = Pattern.compile("<mapper\\s+namespace=\"([^\"]+)\"");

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
                .orShould()
                .callMethod(LocalTime.class, "now")
                .orShould()
                .callMethod(System.class, "currentTimeMillis")
                .orShould()
                .callConstructor(Date.class)
                .because("시각은 주입받은 Clock에서 가져와야 테스트로 고정할 수 있다 (ADR-002, ADR-008). now(clock)을 쓴다")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 시스템_Clock은_ClockConfig에서만_만든다() {
        noClasses()
                .that()
                .doNotHaveFullyQualifiedName(ClockConfig.class.getName())
                .should()
                .callMethod(Clock.class, "systemUTC")
                .orShould()
                .callMethod(Clock.class, "systemDefaultZone")
                .orShould()
                .callMethod(Clock.class, "system", ZoneId.class)
                .because("시스템 시계는 ClockConfig의 빈 하나뿐이다. 주입받아 쓴다 (ADR-008)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 시각_타입은_OffsetDateTime만_쓴다() {
        fields().should(notInvolve(field -> List.of(field.getType())))
                .because("시각은 OffsetDateTime 하나로 통일한다 (docs/conventions.md 3장)")
                .allowEmptyShould(true)
                .check(MAIN);
        codeUnits()
                .should(notInvolve(
                        unit -> Stream.concat(unit.getParameterTypes().stream(), Stream.of(unit.getReturnType()))
                                .toList()))
                .because("시각은 OffsetDateTime 하나로 통일한다 (docs/conventions.md 3장)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 시각에서_날짜를_직접_꺼내지_않는다() {
        noClasses()
                .that()
                .doNotHaveFullyQualifiedName(ServiceTime.class.getName())
                .should()
                .callMethod(OffsetDateTime.class, "toLocalDate")
                .orShould()
                .callMethod(OffsetDateTime.class, "toLocalDateTime")
                .orShould()
                .callMethod(OffsetDateTime.class, "toLocalTime")
                .because(
                        "오프셋에 따라 날짜가 어긋난다. 달력 날짜는 ServiceTime.calendarDateOf, 영업일은 ledger의 영업일 계산을 쓴다 (docs/conventions.md 3장, ADR-008)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    private static final Set<String> FORBIDDEN_TIME_TYPES =
            Set.of(Instant.class.getName(), LocalDateTime.class.getName(), ZonedDateTime.class.getName());

    /** 선언된 타입과 그 타입 인자(Optional<Instant>, List<LocalDateTime> 등)까지 검사한다. */
    private static <T extends HasDescription & HasSourceCodeLocation> ArchCondition<T> notInvolve(
            Function<T, List<JavaType>> declaredTypes) {
        return new ArchCondition<>("not involve " + FORBIDDEN_TIME_TYPES + " in declared types") {
            @Override
            public void check(T item, ConditionEvents events) {
                declaredTypes.apply(item).stream()
                        .flatMap(type -> type.getAllInvolvedRawTypes().stream())
                        .map(JavaClass::getName)
                        .filter(FORBIDDEN_TIME_TYPES::contains)
                        .distinct()
                        .forEach(name -> events.add(SimpleConditionEvent.violated(
                                item, item.getDescription() + " uses " + name + " " + item.getSourceCodeLocation())));
            }
        };
    }

    @Test
    void 매퍼는_Mapper_어노테이션으로_등록한다() {
        classes()
                .that()
                .areInterfaces()
                .and()
                .resideInAPackage("..infrastructure..")
                .and()
                .haveSimpleNameEndingWith("Mapper")
                .should()
                .beAnnotatedWith(Mapper.class)
                .because("매퍼 등록 방식은 @Mapper 하나로 통일한다 (docs/conventions.md 6장)")
                .allowEmptyShould(true)
                .check(MAIN);
        classes()
                .that()
                .areAnnotatedWith(Mapper.class)
                .should()
                .beInterfaces()
                .andShould()
                .resideInAPackage("..infrastructure..")
                .andShould()
                .haveSimpleNameEndingWith("Mapper")
                .because("매퍼는 infrastructure의 <테이블>Mapper 인터페이스다 (docs/conventions.md 2장)")
                .allowEmptyShould(true)
                .check(MAIN);
    }

    @Test
    void 매퍼_XML의_namespace는_Mapper_인터페이스의_전체_이름이다() throws IOException {
        for (Path xml : mapperXmls()) {
            Matcher m = NAMESPACE.matcher(Files.readString(xml));
            assertThat(m.find()).as("%s에 namespace가 없다", xml).isTrue();
            String namespace = m.group(1);
            assertThat(MAIN.contain(namespace) && MAIN.get(namespace).isAnnotatedWith(Mapper.class))
                    .as("%s의 namespace %s는 @Mapper 인터페이스의 전체 이름이어야 한다", xml, namespace)
                    .isTrue();
        }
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
    void 오류는_BusinessException으로_던진다() {
        noClasses()
                .should()
                .dependOnClassesThat()
                .areAssignableTo(ResponseStatusException.class)
                .because(
                        "ResponseStatusException은 오류 코드 체계를 거치지 않는다. ErrorCode와 BusinessException을 쓴다 (docs/conventions.md 4장)")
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
        List<Path> violations = mapperXmls().stream()
                .filter(ArchitectureRulesTest::containsStringSubstitution)
                .toList();
        assertThat(violations)
                .as("${}는 SQL 인젝션 위험이 있다. #{}로 바인딩한다 (docs/conventions.md)")
                .isEmpty();
    }

    private static List<Path> mapperXmls() throws IOException {
        if (!Files.exists(MAPPER_DIR)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(MAPPER_DIR)) {
            return files.filter(p -> p.toString().endsWith(".xml")).toList();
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
