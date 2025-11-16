package br.com.sf.json2json.transformer.api.domain.exception

import java.text.MessageFormat
import java.util.*

abstract class ValidationError {
    val errorCode: String?
    val description: String?

    constructor(errorCode: String, bundle: ResourceBundle) {
        this.errorCode = errorCode
        this.description =
            if (bundle.containsKey(errorCode)) bundle.getString(errorCode) else errorCode
    }

    constructor(errorCode: String, bundle: ResourceBundle, vararg params: Any?) {
        this.errorCode = errorCode
        this.description = MessageFormat.format(bundle.getString(errorCode), *params)
    }

    override fun toString(): String {
        return StringBuilder()
            .append("\t")
            .append("errorCode=")
            .append(errorCode)
            .append(" : ")
            .append("description=")
            .append(description)
            .append("\n")
            .toString()
    }
}
