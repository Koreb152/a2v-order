package com.a2v.server.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        SecurityScheme jwtScheme = new SecurityScheme()
            .type(SecurityScheme.Type.APIKEY)
            .in(SecurityScheme.In.HEADER)
            .name("Authorization")
            .description("粘贴完整值: Bearer eyJ...（包含 Bearer 前缀）");

        return new OpenAPI()
            .info(new Info()
                .title("A2V 订单统筹工作台 API")
                .version("1.0")
                .description("A2V 订单统筹工作台后端接口文档")
                .contact(new Contact().name("A2V Team")))
            .addSecurityItem(new SecurityRequirement().addList("JWT"))
            .schemaRequirement("JWT", jwtScheme);
    }
}
