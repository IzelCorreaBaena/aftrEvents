package com.example.aftrevents.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasCompraTest {

    private fun asistente(
        nombre: String = "Ana",
        apellidos: String = "Pérez",
        documento: String = "12345678Z",
        email: String = "ana@example.com"
    ) = DatosAsistente(nombre, apellidos, documento, email)

    @Test fun maximoEsDiez() = assertEquals(10, MAX_ENTRADAS_POR_COMPRA)

    @Test fun cantidadCeroEsMenorQueMinimo() =
        assertEquals(ResultadoCantidad.MENOR_QUE_MINIMO, validarCantidad(0))

    @Test fun cantidadNegativaEsMenorQueMinimo() =
        assertEquals(ResultadoCantidad.MENOR_QUE_MINIMO, validarCantidad(-3))

    @Test fun cantidadUnoEsValida() = assertTrue(validarCantidad(1).esValida)

    @Test fun cantidadDiezEsValida() = assertTrue(validarCantidad(10).esValida)

    @Test fun cantidadOnceSuperaMaximo() {
        assertEquals(ResultadoCantidad.SUPERA_MAXIMO, validarCantidad(11))
        assertFalse(validarCantidad(11).esValida)
    }

    @Test fun dniValidoConLetraCorrecta() {
        assertTrue(esDocumentoValido("12345678Z"))
        assertTrue(esDocumentoValido("00000000T"))
    }

    @Test fun dniAceptaMinusculasEspaciosYGuiones() {
        assertTrue(esDocumentoValido("12345678z"))
        assertTrue(esDocumentoValido(" 12345678-Z "))
    }

    @Test fun dniConLetraIncorrectaEsInvalido() = assertFalse(esDocumentoValido("12345678A"))

    @Test fun dniConFormatoIncorrectoEsInvalido() {
        assertFalse(esDocumentoValido(""))
        assertFalse(esDocumentoValido("1234567Z"))
        assertFalse(esDocumentoValido("123456789Z"))
        assertFalse(esDocumentoValido("ABCDEFGHZ"))
        assertFalse(esDocumentoValido("12345678"))
    }

    @Test fun nieValidoConLetraCorrecta() {
        assertTrue(esDocumentoValido("X1234567L"))
        assertTrue(esDocumentoValido("Y1234567X"))
        assertTrue(esDocumentoValido("Z1234567R"))
    }

    @Test fun nieConLetraIncorrectaOPrefijoInvalidoEsInvalido() {
        assertFalse(esDocumentoValido("X1234567A"))
        assertFalse(esDocumentoValido("A1234567L"))
    }

    @Test fun normalizarDocumento() =
        assertEquals("12345678Z", normalizarDocumento(" 1234 5678-z "))

    @Test fun emailsValidos() {
        assertTrue(esEmailValido("a@b.com"))
        assertTrue(esEmailValido("  nombre.apellido+tag@sub.dominio.es "))
    }

    @Test fun emailsInvalidos() {
        assertFalse(esEmailValido(""))
        assertFalse(esEmailValido("sinarroba.com"))
        assertFalse(esEmailValido("a@b"))
        assertFalse(esEmailValido("a@b.c"))
        assertFalse(esEmailValido("a b@c.com"))
        assertFalse(esEmailValido("@c.com"))
    }

    @Test fun asistenteCorrectoNoTieneErrores() =
        assertTrue(validarAsistente(asistente()).isEmpty())

    @Test fun asistenteConTodoMalDevuelveLosCuatroCampos() {
        val r = validarAsistente(DatosAsistente("  ", "", "xx", "no"))
        assertEquals(CampoAsistente.entries.toSet(), r)
    }

    @Test fun validarAsistentesIndicaIndiceYCampo() {
        val lista = listOf(
            asistente(),
            asistente(nombre = "", email = "mal", documento = "00000000T"),
            asistente(documento = "12345678A")
        )
        val errores = validarAsistentes(lista)
        assertEquals(
            setOf(
                ErrorAsistente(1, CampoAsistente.NOMBRE),
                ErrorAsistente(1, CampoAsistente.EMAIL),
                ErrorAsistente(2, CampoAsistente.DOCUMENTO)
            ),
            errores.toSet()
        )
        assertEquals(3, errores.size)
    }

    @Test fun listaVaciaNoTieneErrores() = assertTrue(validarAsistentes(emptyList()).isEmpty())

    @Test fun documentoRepetidoMarcaSoloLosDuplicados() {
        val lista = listOf(asistente(), asistente(documento = " 12345678-z "), asistente(documento = "00000000T"))
        assertEquals(listOf(ErrorAsistente(1, CampoAsistente.DOCUMENTO)), validarAsistentes(lista))
        assertEquals(setOf(1), indicesDocumentoRepetido(lista))
    }

    @Test fun documentosDistintosNoSonRepetidos() =
        assertTrue(indicesDocumentoRepetido(listOf(asistente(), asistente(documento = "00000000T"))).isEmpty())

    @Test fun longitudesMaximas() {
        assertTrue(validarAsistente(asistente(nombre = "a".repeat(100))).isEmpty())
        assertEquals(setOf(CampoAsistente.NOMBRE), validarAsistente(asistente(nombre = "a".repeat(101))))
        assertEquals(setOf(CampoAsistente.APELLIDOS), validarAsistente(asistente(apellidos = "a".repeat(101))))
        val largo = "a".repeat(250) + "@b.com"
        assertEquals(setOf(CampoAsistente.EMAIL), validarAsistente(asistente(email = largo)))
    }
}
