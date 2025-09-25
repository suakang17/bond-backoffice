package com.bank.bondbackoffice.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger API 문서 설정
 * 카카오뱅크 채권 백오피스 API 문서화
 */
@Configuration
public class SwaggerConfig {
    
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("카카오뱅크 채권 백오피스 API")
                        .description("카카오뱅크 채권 백오피스 시스템의 REST API 문서입니다.\n\n" +
                                "주요 기능:\n" +
                                "- 채권 등록 및 관리\n" +
                                "- 채권 매매 거래\n" +
                                "- 포트폴리오 관리\n" +
                                "- DVP 정산 처리\n" +
                                "- KOFIA 보고 관리")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("카카오뱅크 개발팀")
                                .email("dev@kakaobank.com")
                                .url("https://www.kakaobank.com"))
                        .license(new License()
                                .name("Kakao Bank License")
                                .url("https://www.kakaobank.com/license")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("로컬 개발 서버"),
                        new Server()
                                .url("https://dev-api.kakaobank.com")
                                .description("개발 서버"),
                        new Server()
                                .url("https://api.kakaobank.com")
                                .description("운영 서버")
                ));
    }
}
