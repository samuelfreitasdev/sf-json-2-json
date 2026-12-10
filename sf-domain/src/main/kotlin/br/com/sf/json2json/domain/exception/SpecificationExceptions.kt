package br.com.sf.json2json.domain.exception

class SpecificationNotFoundException(name: String) :
    RuntimeException("Specification '$name' not found")

class InvalidSpecificationNameException(name: String) :
    RuntimeException(
        "Specification name '$name' must not be blank, start or end with a space, or be longer " +
            "than ${'$'}{SpecificationNames.MAX_LENGTH} characters",
    )

/** What a specification name may be: it names the resource in the API's URLs. */
object SpecificationNames {
    /** The size of the `NAME` column. */
    const val MAX_LENGTH = 100

    fun isValid(name: String): Boolean =
        name.isNotBlank() && name == name.trim() && name.length <= MAX_LENGTH
}

class SpecificationAlreadyExistsException(name: String) :
    RuntimeException("Specification '$name' already exists")
