package com.nomina.api.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "JWT token obtenido via POST /api/auth/login. También soporta tokens OAuth2 (oauth2_...)")
@SecurityScheme(name = "apiKeyAuth", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER, paramName = "X-API-Key",
        description = "API Key del usuario. Se obtiene al registrarse.")
@SecurityScheme(name = "sessionAuth", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER, paramName = "X-Session-Id",
        description = "Session ID obtenido via POST /api/auth/session/login")
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic",
        description = "HTTP Basic Authentication (username:password)")
public class OpenApiConfig {

    @Bean
    public OpenAPI nominaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sistema de Nómina - API REST")
                        .description("""
                                ## API de Gestión de Nómina Colombiana

                                ### 🔐 Autenticación por Rol
                                Cada rol tiene métodos de autenticación específicos definidos en la base de datos:

                                | Rol | Métodos Permitidos |
                                |-----|-------------------|
                                | **ADMIN** | BASIC, API_KEY, JWT, OAUTH2, SESSION |
                                | **CONTADOR** | BASIC, API_KEY, JWT |
                                | **USUARIO** | JWT, SESSION |
                                | **AUDITOR** | API_KEY |

                                ### 👥 Usuarios de Prueba
                                | Usuario | Contraseña | Rol |
                                |---------|-----------|-----|
                                | admin | admin123 | ADMIN |
                                | contador | contador123 | CONTADOR |
                                | usuario | user123 | USUARIO |
                                | auditor | auditor123 | AUDITOR |

                                ### 📋 Flujo de Planillas
                                BORRADOR → EN_REVISION → APROBADA → PAGADA (ANULADA desde cualquier estado)

                                ### 💳 Pasarela de Pagos
                                **Tarjetas (CREDIT_CARD, DEBIT_CARD):** initiate → confirm
                                **Billeteras digitales (NEQUI, DAVIPLATA):** initiate → otp/send → otp/verify → confirm
                                **PSE:** initiate → confirm (simulación de redirección bancaria)

                                Tarjeta de prueba: `4111111111111111` (éxito), `4000000000000002` (rechazo)

                                ### 🔑 OTP para Billeteras Digitales
                                - Código de 6 dígitos numéricos
                                - Válido por 5 minutos
                                - Máximo 3 intentos de verificación
                                - En desarrollo: el código aparece en los **logs del servidor**

                                ### 💰 Cálculos de Nómina Colombiana
                                - Salud empleado: 4% | Patronal: 8.5%
                                - Pensión empleado: 4% | Patronal: 12%
                                - ARL: 0.522% | Caja: 4% | ICBF: 3% | SENA: 2%
                                - Auxilio de transporte: $162,000 (salario ≤ 2 SMMLV)
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("Nómina API").email("api@nomina.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("https://pruebasapi-backend.onrender.com").description("Servidor local")
                ));
    }
}