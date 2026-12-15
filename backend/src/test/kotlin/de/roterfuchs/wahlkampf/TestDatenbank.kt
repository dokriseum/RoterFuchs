package de.roterfuchs.wahlkampf

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

@TestConfiguration(proxyBeanMethods = false)
class TestDatenbank {

    @Bean
    @ServiceConnection
    fun postgis(): PostgreSQLContainer = PostgreSQLContainer(
        DockerImageName.parse("postgis/postgis:18-3.7").asCompatibleSubstituteFor("postgres"),
    )
}
