package br.com.sf.json2json.controller

import br.com.sf.json2json.core.domain.exception.SpecificationAlreadyExistsException
import br.com.sf.json2json.core.domain.exception.SpecificationNotFoundException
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
}
