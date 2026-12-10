package br.com.sf.json2json.controller

import br.com.sf.json2json.transformer.JsonTransformer
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * What a spec can name, as the engine knows it: its operators, with the type of value each works on
 * and whether it takes an operand, and its processors. A spec editor offers these.
 */
@RestController
@RequestMapping("/api", produces = [MediaType.APPLICATION_JSON_VALUE])
class CatalogController(private val transformer: JsonTransformer) {

    @GetMapping("/operators")
    fun operators(): List<OperatorInfo> =
        transformer.operators.map { OperatorInfo(it.name, it.type.name, it.unary) }

    @GetMapping("/processors")
    fun processors(): List<ProcessorInfo> = transformer.processors.map { ProcessorInfo(it.name) }

    /** An operator: its [name], the [type] of value it works on, and whether it is [unary]. */
    data class OperatorInfo(val name: String, val type: String, val unary: Boolean)

    data class ProcessorInfo(val name: String)
}
