package br.com.sf.json2json.core.domain.exception

class SpecificationNotFoundException(name: String) :
    RuntimeException("Specification '$name' not found")

class SpecificationAlreadyExistsException(name: String) :
    RuntimeException("Specification '$name' already exists")
