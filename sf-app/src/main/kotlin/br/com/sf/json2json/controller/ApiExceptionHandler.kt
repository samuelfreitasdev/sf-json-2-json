package br.com.sf.json2json.controller

import br.com.sf.json2json.domain.exception.SpecificationAlreadyExistsException
import br.com.sf.json2json.domain.exception.SpecificationNotFoundException
import br.com.sf.json2json.transformer.api.domain.exception.TransformationException
import br.com.sf.json2json.transformer.api.domain.exception.TransformationSpecValidationException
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

    @ExceptionHandler(TransformationSpecValidationException::class)
    fun invalidSpecification(ex: TransformationSpecValidationException): ProblemDetail =
        badRequest("Invalid specification", ex).apply {
            setProperty(
                "errors",
                ex.errors.map { mapOf("code" to it.code, "description" to it.description) },
            )
        }

    @ExceptionHandler(TransformationException::class, IllegalArgumentException::class)
    fun transformationFailed(ex: RuntimeException): ProblemDetail =
        badRequest("Transformation failed", ex)

    private fun badRequest(title: String, ex: Exception): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.message).apply {
            this.title = title
        }
}
