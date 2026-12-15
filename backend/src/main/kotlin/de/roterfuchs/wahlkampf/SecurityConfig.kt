package de.roterfuchs.wahlkampf

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
class SecurityConfig {

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http {
            // keine Cookies, nur Bearer-Token, deshalb ohne CSRF-Token
            csrf { disable() }
            cors { }
            sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
            headers {
                contentSecurityPolicy { policyDirectives = "default-src 'none'; frame-ancestors 'none'" }
                referrerPolicy { }
            }
            authorizeHttpRequests {
                authorize("/actuator/health", permitAll)
                // sonst wird aus jedem 404 oder 400 ein 401, weil /error selbst gesperrt ist
                authorize("/error", permitAll)
                authorize("/api/oeffentlich/**", permitAll)
                authorize("/api/**", authenticated)
                authorize(anyRequest, denyAll)
            }
            // Aussteller und Audience prüft Spring über spring.security.oauth2.resourceserver.jwt
            oauth2ResourceServer { jwt { } }
        }
        return http.build()
    }

    /** Die Apps brauchen kein CORS. Nur eine Webseite unter einer eigenen Adresse trägt sich hier ein. */
    @Bean
    fun corsConfigurationSource(@Value("\${wahlkampf.cors.erlaubt:}") erlaubt: List<String>): CorsConfigurationSource {
        val config = CorsConfiguration().apply {
            allowedOrigins = erlaubt.filter { it.isNotBlank() }
            allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE")
            allowedHeaders = listOf("Authorization", "Content-Type")
            maxAge = 3600
        }
        return UrlBasedCorsConfigurationSource().apply { registerCorsConfiguration("/api/**", config) }
    }
}
