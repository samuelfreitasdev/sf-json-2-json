package br.com.sf.json2json.controller

import br.com.sf.json2json.domain.exception.InvalidSpecificationNameException
import br.com.sf.json2json.domain.exception.SpecificationAlreadyExistsException
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.transformer.SpecValidationException
import br.com.sf.json2json.transformer.TransformationException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** Maps domain errors to RFC 9457 problem responses. */
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(SpecificationNotFoundException::class)
    fun notFound(ex: SpecificationNotFoundException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message)

    @ExceptionHandler(SpecificationAlreadyExistsException::class)
    fun conflict(ex: SpecificationAlreadyExistsException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.message)

    @ExceptionHandler(InvalidSpecificationNameException::class)
    fun invalidName(ex: InvalidSpecificationNameException): ProblemDetail =
        badRequest("Invalid specification name", ex)

    @ExceptionHandler(SpecValidationException::class)
    fun invalidSpecification(ex: SpecValidationException): ProblemDetail =
        badRequest("Invalid specification", ex).apply {
            setProperty(
                "errors",
                ex.errors.map { error ->
                    buildMap {
                        put("code", error.code)
                        put("description", error.description)
                        error.mapping?.let { put("mapping", it) }
                    }
                },
            )
        }

    @ExceptionHandler(TransformationException::class)
    fun transformationFailed(ex: TransformationException): ProblemDetail =
        badRequest("Transformation failed", ex).apply {
            setProperty("code", ex.code)
            ex.mapping?.let { setProperty("mapping", it) }
        }

    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidInput(ex: IllegalArgumentException): ProblemDetail =
        badRequest("Transformation failed", ex)

    private fun badRequest(title: String, ex: Exception): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.message).apply {
            this.title = title
        }
}
