package de.roterfuchs.wahlkampf

import org.junit.jupiter.api.Test
import org.springframework.modulith.core.ApplicationModules
import org.springframework.modulith.docs.Documenter

class ModuleTest {

    private val module = ApplicationModules.of(WahlkampfApplication::class.java)

    @Test
    fun `Module greifen nur ueber ihre API aufeinander zu`() {
        module.verify()
    }

    @Test
    fun doku() {
        Documenter(module).writeModulesAsPlantUml()
    }
}
