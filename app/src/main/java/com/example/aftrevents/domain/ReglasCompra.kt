package com.example.aftrevents.domain

const val MAX_ENTRADAS_POR_COMPRA = 10
const val MAX_NOMBRE = 100
const val MAX_EMAIL = 254

/** Datos de la persona que usará cada entrada. */
data class DatosAsistente(
    val nombre: String,
    val apellidos: String,
    val documento: String,
    val email: String
)

enum class CampoAsistente { NOMBRE, APELLIDOS, DOCUMENTO, EMAIL }

/** Error de un campo del asistente número [indice] (base 0). */
data class ErrorAsistente(val indice: Int, val campo: CampoAsistente)

enum class ResultadoCantidad {
    VALIDA, MENOR_QUE_MINIMO, SUPERA_MAXIMO;

    val esValida: Boolean get() = this == VALIDA
}

fun validarCantidad(n: Int): ResultadoCantidad = when {
    n < 1 -> ResultadoCantidad.MENOR_QUE_MINIMO
    n > MAX_ENTRADAS_POR_COMPRA -> ResultadoCantidad.SUPERA_MAXIMO
    else -> ResultadoCantidad.VALIDA
}

private val REGEX_EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")
private val REGEX_DNI = Regex("^[0-9]{8}[A-Z]$")
private val REGEX_NIE = Regex("^[XYZ][0-9]{7}[A-Z]$")
private const val LETRAS_CONTROL = "TRWAGMYFPDXBNJZSQVHLCKE"

fun normalizarDocumento(documento: String): String =
    documento.filter { !it.isWhitespace() && it != '-' }.uppercase()

fun esEmailValido(email: String): Boolean = REGEX_EMAIL.matches(email.trim())

/** DNI (8 cifras + letra) o NIE (X/Y/Z + 7 cifras + letra) con letra de control correcta. */
fun esDocumentoValido(documento: String): Boolean {
    val doc = normalizarDocumento(documento)
    val numero = when {
        REGEX_DNI.matches(doc) -> doc.substring(0, 8)
        REGEX_NIE.matches(doc) -> ("XYZ".indexOf(doc[0]).toString() + doc.substring(1, 8))
        else -> return false
    }
    return LETRAS_CONTROL[(numero.toInt() % 23)] == doc.last()
}

/** Campos inválidos de un asistente (vacío = todo correcto). */
fun validarAsistente(a: DatosAsistente): Set<CampoAsistente> = buildSet {
    if (a.nombre.isBlank() || a.nombre.trim().length > MAX_NOMBRE) add(CampoAsistente.NOMBRE)
    if (a.apellidos.isBlank() || a.apellidos.trim().length > MAX_NOMBRE) add(CampoAsistente.APELLIDOS)
    if (!esDocumentoValido(a.documento)) add(CampoAsistente.DOCUMENTO)
    if (a.email.trim().length > MAX_EMAIL || !esEmailValido(a.email)) add(CampoAsistente.EMAIL)
}

/** Valida toda la lista y devuelve los errores con el índice del asistente. */
fun validarAsistentes(asistentes: List<DatosAsistente>): List<ErrorAsistente> {
    val errores = asistentes.flatMapIndexed { i, a -> validarAsistente(a).map { ErrorAsistente(i, it) } }
    val repetidos = indicesDocumentoRepetido(asistentes).map { ErrorAsistente(it, CampoAsistente.DOCUMENTO) }
    return (errores + repetidos).distinct()
}

/** Índices de asistentes cuyo documento (normalizado) ya aparece en otro anterior de la misma compra. */
fun indicesDocumentoRepetido(asistentes: List<DatosAsistente>): Set<Int> {
    val vistos = mutableSetOf<String>()
    val repetidos = mutableSetOf<Int>()
    asistentes.forEachIndexed { i, a ->
        val doc = normalizarDocumento(a.documento)
        if (doc.isNotEmpty() && !vistos.add(doc)) repetidos.add(i)
    }
    return repetidos
}

