# Infrastructure Layer

## 개요
Infrastructure Layer는 기술적 구현과 외부 시스템 연동을 담당합니다.
도메인과 애플리케이션 계층의 인터페이스를 구현하여 실제 기술 스택과 연결하며, 외부 의존성을 격리합니다.

## 패키지 구조

### Adapter (`adapter/`)
외부 시스템과의 연동을 위한 어댑터 구현체

#### Controller (`adapter/controller/`)
REST API 엔드포인트 제공

##### `BondController.java`
**기술적 책임**: 채권 관리 API 엔드포인트 제공
```java
@RestController
@RequestMapping("/api/v1/bonds")
@Tag(name = "채권 관리", description = "채권 등록, 조회, 수정 API")
public class BondController {
    
    @PostMapping
    @Operation(summary = "채권 등록", description = "새로운 채권을 시스템에 등록합니다")
    public ResponseEntity<BondResponseDto> registerBond(@Valid @RequestBody BondCreateDto createDto) {
        BondResponseDto response = bondManagementUseCase.registerBond(createDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
```

**적용 기술**:
- **OpenAPI 3.0 문서화**
- **입력 검증**

#### Repository (`adapter/repository/`)
JPA Repository 구현체

##### `JpaBondRepository.java`
**기술적 책임**: 도메인 Repository 인터페이스의 JPA 구현
```java
@Repository
public interface JpaBondRepository extends JpaRepository<Bond, Long>, BondRepository {
    
    @Query("SELECT b FROM Bond b WHERE b.creditRating IN :investmentGrades")
    List<Bond> findInvestmentGradeBonds(@Param("investmentGrades") List<String> investmentGrades);
    
    @Query("SELECT b FROM Bond b " +
           "WHERE b.maturityDate BETWEEN :fromDate AND :toDate " +
           "ORDER BY b.maturityDate ASC")
    List<Bond> findNearMaturityBonds(@Param("fromDate") LocalDate fromDate, 
                                   @Param("toDate") LocalDate toDate);
}
```

### Config (`config/`)
시스템 설정 및 구성

#### `SwaggerConfig.java`
**기술적 책임**: SpringDoc OpenAPI 설정
```java
@Configuration
public class SwaggerConfig {
    
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("채권 백오피스 API")
                .version("1.0.0")
                .description("채권 관리 및 거래 처리를 위한 백오피스 시스템 API"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth", 
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
```

#### `GlobalExceptionHandler.java`
**기술적 책임**: 전역 예외 처리 및 표준 응답 형식
```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    @ExceptionHandler(BondBackofficeException.class)
    public ResponseEntity<ErrorResponse> handleBondBackofficeException(BondBackofficeException e, WebRequest request) {
        log.warn("비즈니스 예외 발생: {}", e.getMessage());
        
        ErrorResponse errorResponse = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
            .message(e.getMessage())
            .path(getPath(request))
            .build();
            
        return ResponseEntity.badRequest().body(errorResponse);
    }
}
```

### 1. 데이터베이스 최적화
```java
// 인덱스 설정
@Entity
@Table(name = "bonds", indexes = {
    @Index(name = "idx_bond_issuer", columnList = "issuer"),
    @Index(name = "idx_bond_maturity", columnList = "maturity_date"),
    @Index(name = "idx_bond_isin", columnList = "isin_code", unique = true)
})
public class Bond {
    // ...
}
```

### 2. 캐싱 전략
```java
@Configuration
@EnableCaching
public class CacheConfig {
    
    @Bean
    public CacheManager cacheManager() {
        ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager();
        cacheManager.setCacheNames(Arrays.asList("bondStats", "tradingLimits"));
        return cacheManager;
    }
}

// 서비스에서 캐시 활용
@Cacheable(value = "bondStats", key = "#issuer")
public BondStatisticsDto getBondStatsByIssuer(String issuer) {
}
```

## 테스트 전략

### 1. API 통합 테스트
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class BondControllerIntegrationTest {
    
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");
    
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Test
    void 채권_등록_API_테스트() {
        // given
        BondCreateDto createDto = BondCreateDto.builder()
            .isinCode("KR1234567890")
            .bondName("테스트 국채")
            .couponRate(new BigDecimal("0.03"))
            .build();
        
        // when
        ResponseEntity<BondResponseDto> response = restTemplate.postForEntity(
            "/api/v1/bonds", createDto, BondResponseDto.class);
        
        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getIsinCode()).isEqualTo("KR1234567890");
    }
}
```

