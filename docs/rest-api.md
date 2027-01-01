# REST API

`sf-app` stores specs in PostgreSQL, versions them by name and runs them. The OpenAPI document is
at `/v3/api-docs` and the Swagger UI at `/swagger-ui.html` while the app runs.

## Transform

| Method and path                            | Body                          | Returns                          |
|--------------------------------------------|-------------------------------|----------------------------------|
| `POST /api/transform`                      | `{ "specification", "input" }` | the output                      |
| `POST /api/transform/trace`                | `{ "specification", "input" }` | `{ "output", "trace", "input" }`, see [Tracing](library.md#tracing) |
| `POST /api/specification/{name}/transform` | the input                     | the output of the active version |

```bash
curl -s localhost:8080/api/transform -H 'Content-Type: application/json' -d '{
  "input": { "order": { "id": "ORD-1" } },
  "specification": { "mappings": [{ "source": "$.order.id", "target": "$.invoice.number" }] }
}'
# {"invoice":{"number":"ORD-1"}}
```

The two draft endpoints, `/api/transform` and `/api/transform/trace`, tell how long the engine
took in a [`Server-Timing`](https://developer.mozilla.org/docs/Web/HTTP/Headers/Server-Timing)
header, in milliseconds: `Server-Timing: transform;dur=5.432`. It counts the transformation only,
not the network or the reading and writing of the JSON bodies; browsers show it in their network
tools.

Their responses have no indentation; `?compact=false` indents them.

## Specs

| Method and path                         | Body               | Returns                                              |
|-----------------------------------------|--------------------|------------------------------------------------------|
| `GET /api/specification?q=&page=0&size=25` | —               | a page with the active version of each spec whose name contains `q` (case ignored); `page` from 0, `size` from 1 to 100 |
| `GET /api/specification/{name}`         | —                  | every version, newest first, and `currentVersion`    |
| `POST /api/specification`               | a spec             | `201` and the saved spec, as version 1               |
| `POST /api/specification/{name}/update` | a spec             | `204`; saves the next version and makes it active    |
| `DELETE /api/specification/{name}`      | —                  | `204`; removes every version                         |

A spec to save:

```json
{
  "name": "order-invoice",
  "description": "Builds an invoice from an order",
  "specification": {
    "lookups": {},
    "mappings": [{ "source": "$.order.id", "target": "$.invoice.number" }]
  }
}
```

A saved spec also has its `version`, `isActive` and `createdAt`, the time it was saved as a UTC
instant (`"2026-12-10T18:18:28.270021Z"`).

The specification is validated before it is saved. The name names the spec in the URLs: it must
not be blank, start or end with a space, or be longer than 100 characters.

## Operators and processors

What a spec can name, as the running engine knows it, for a spec editor to offer:

| Method and path       | Returns                                                                        |
|-----------------------|--------------------------------------------------------------------------------|
| `GET /api/operators`  | `[{ "name": "ADD", "type": "NUMBER", "unary": false }, …]`: each operator, the type of value it works on (`NUMBER`, `WHOLE_NUMBER`, `TEXT`, `BOOLEAN`) and whether it takes no operand |
| `GET /api/processors` | `[{ "name": "UNWRAP" }, …]`: each pre- and post-processor                       |

## Errors

Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problems:

| Status | Title / cause                                                        |
|--------|----------------------------------------------------------------------|
| `400`  | `Invalid specification`: the spec failed [validation](spec-reference.md#validation) |
| `400`  | `Transformation failed`: the spec cannot be applied to this input    |
| `400`  | `Invalid specification name`: see [Specs](#specs)                     |
| `400`  | The body is not valid JSON, gives the same name twice in one object, has a field the API does not know, or misses a required one; or `page`/`size` is out of range |
| `404`  | No spec with that name                                               |
| `409`  | A spec with that name already exists                                 |
| `413`  | The request body is over the [size limit](running.md#request-size), 256 KB by default |

```json
{
  "title": "Transformation failed",
  "status": 400,
  "detail": "Invalid operator 'ADD', expected 'numeric' but found 'string'.",
  "code": "WRONG_VALUE_TYPE",
  "mapping": 2,
  "instance": "/api/transform"
}
```

`mapping` is the index, in `mappings`, of the mapping that failed; it is left out when no mapping
did, as when a processor rejects the input.

An invalid spec also lists every problem, with a stable code:

```json
{
  "title": "Invalid specification",
  "status": 400,
  "detail": "UNKNOWN_OPERATOR: Operator 'FOO' is not a recognized operator.",
  "errors": [
    { "code": "UNKNOWN_OPERATOR", "description": "Operator 'FOO' is not a recognized operator.", "mapping": 0 }
  ]
}
```

Each problem in a mapping has its index in `mapping`; a problem outside the mappings, such as a
badly named lookup table, has none.
