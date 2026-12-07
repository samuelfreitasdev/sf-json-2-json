// Ready-made specs for the Debugger, one group per section of the spec reference and the
// operations page. Each one runs as is; the errors group shows what an invalid spec or input does.

export interface DebuggerExample {
  title: string;
  description: string;
  spec: object;
  input: unknown;
}

export interface ExampleGroup {
  name: string;
  examples: DebuggerExample[];
}

const order = {
  order: {
    id: 'ORD-1',
    status: 'P',
    customer: { first: 'Ana', last: 'Silva' },
    items: [
      { sku: 'A-1', price: 30.0, qty: 2 },
      { sku: 'B-2', price: 100.0, qty: 1 },
    ],
  },
};

export const EXAMPLE_GROUPS: ExampleGroup[] = [
  {
    name: 'Getting started',
    examples: [
      {
        title: 'Invoice from an order',
        description: 'A lookup, a constant, a concatenation and a per-item product.',
        spec: {
          lookupTables: [{ tableName: 'statuses', tableData: { P: 'PAID' } }],
          pathMappings: [
            { source: '$.order.id', target: '$.invoice.number' },
            { source: '$.order.status', target: '$.invoice.status', lookupTable: 'statuses' },
            { target: '$.invoice.currency', additionalTransform: { constantSourceValue: 'BRL' } },
            {
              source: '$.order.customer.first',
              target: '$.invoice.greeting',
              additionalTransform: { operator: 'LHS_STRING_CONCAT', constantSourceValue: 'Dear ' },
            },
            { source: '$.order.items[*].sku', target: '$.invoice.lines[*].sku' },
            {
              source: '$.order.items[*].price',
              target: '$.invoice.lines[*].total',
              additionalTransform: { operator: 'MUL', sourcePath: '$.order.items[*].qty' },
            },
          ],
        },
        input: order,
      },
      {
        title: 'Rename and reshape',
        description: 'Copy fields to new names and nest them under new objects.',
        spec: {
          pathMappings: [
            { source: '$.order.id', target: '$.id' },
            { source: '$.order.customer.first', target: '$.customer.name.given' },
            { source: '$.order.customer.last', target: '$.customer.name.family' },
            { source: '$.order.items', target: '$.lines' },
          ],
        },
        input: order,
      },
    ],
  },
  {
    name: 'Paths',
    examples: [
      {
        title: 'Indexes and odd keys',
        description: 'First and last element, and keys with spaces or dots in bracket notation.',
        spec: {
          pathMappings: [
            { source: '$.items[0].sku', target: '$.first' },
            { source: '$.items[-1].sku', target: '$.last' },
            { source: "$.customer['first name']", target: "$.contact['given name']" },
            { source: "$['meta.version']", target: '$.version' },
          ],
        },
        input: {
          customer: { 'first name': 'Ana' },
          'meta.version': 3,
          items: [{ sku: 'A-1' }, { sku: 'B-2' }, { sku: 'C-3' }],
        },
      },
      {
        title: 'Filters, deep scan and functions',
        description: 'Select with a filter, find every key with `..`, aggregate with a function.',
        spec: {
          pathMappings: [
            { source: '$.items[?(@.qty > 1)].sku', target: '$.bulkSkus' },
            { source: '$..sku', target: '$.allSkus' },
            { source: '$.sum($.items[*].price)', target: '$.totals.price' },
            { source: '$.items.length()', target: '$.totals.lines' },
          ],
        },
        input: {
          items: [
            { sku: 'A-1', price: 30, qty: 2 },
            { sku: 'B-2', price: 100, qty: 1 },
            { sku: 'C-3', price: 5, qty: 10 },
          ],
        },
      },
    ],
  },
  {
    name: 'Arrays and wildcards',
    examples: [
      {
        title: 'Element by element',
        description: 'With [*] on both sides, each element keeps its index, at any depth.',
        spec: {
          pathMappings: [
            { source: '$.orders[*].id', target: '$.invoices[*].number' },
            { source: '$.orders[*].items[*].sku', target: '$.invoices[*].lines[*].sku' },
          ],
        },
        input: {
          orders: [
            { id: 'ORD-1', items: [{ sku: 'A-1' }, { sku: 'B-2' }] },
            { id: 'ORD-2', items: [{ sku: 'C-3' }] },
          ],
        },
      },
      {
        title: 'Flatten nested lists',
        description: 'Fewer wildcards in the target flatten the inner lists into one.',
        spec: {
          pathMappings: [{ source: '$.orders[*].items[*].sku', target: '$.allSkus[*]' }],
        },
        input: {
          orders: [{ items: [{ sku: 'A-1' }, { sku: 'B-2' }] }, { items: [{ sku: 'C-3' }] }],
        },
      },
      {
        title: 'Input that is an array',
        description: 'The root of the input can be a list.',
        spec: {
          pathMappings: [{ source: '$[*].name', target: '$.people[*].fullName' }],
        },
        input: [{ name: 'Ana' }, { name: 'Bruno' }, { name: 'Carla' }],
      },
    ],
  },
  {
    name: 'Constants',
    examples: [
      {
        title: 'Fixed values',
        description: 'A mapping without a source writes its constant: text, a number or a boolean.',
        spec: {
          pathMappings: [
            { source: '$.id', target: '$.invoice.number' },
            { target: '$.invoice.currency', additionalTransform: { constantSourceValue: 'BRL' } },
            { target: '$.invoice.version', additionalTransform: { constantSourceValue: 2 } },
            { target: '$.invoice.draft', additionalTransform: { constantSourceValue: false } },
          ],
        },
        input: { id: 'ORD-1' },
      },
      {
        title: 'Fill every element of a list',
        description: 'A constant with [*] in its target fills each element the other mappings wrote.',
        spec: {
          pathMappings: [
            { target: '$.lines[*].unit', additionalTransform: { constantSourceValue: 'UN' } },
            { source: '$.items[*].sku', target: '$.lines[*].sku' },
          ],
        },
        input: { items: [{ sku: 'A-1' }, { sku: 'B-2' }, { sku: 'C-3' }] },
      },
    ],
  },
  {
    name: 'Lookup tables',
    examples: [
      {
        title: 'Translate codes',
        description: 'Codes become labels; a code missing from the table is written unchanged.',
        spec: {
          lookupTables: [
            { tableName: 'statuses', tableData: { P: 'PAID', C: 'CANCELLED' } },
            { tableName: 'countries', tableData: { BR: 'Brazil', PT: 'Portugal' } },
          ],
          pathMappings: [
            { source: '$.status', target: '$.status', lookupTable: 'statuses' },
            { source: '$.country', target: '$.country', lookupTable: 'countries' },
          ],
        },
        input: { status: 'P', country: 'AR' },
      },
      {
        title: 'Lists and rich values',
        description: 'A list is translated element by element; values can be objects or numbers.',
        spec: {
          lookupTables: [
            {
              tableName: 'plans',
              tableData: { '1': { name: 'Basic', price: 10 }, '2': { name: 'Pro', price: 30 } },
            },
          ],
          pathMappings: [
            { source: '$.subscriptions[*].plan', target: '$.plans[*]', lookupTable: 'plans' },
          ],
        },
        input: { subscriptions: [{ plan: 1 }, { plan: 2 }, { plan: 1 }] },
      },
    ],
  },
  {
    name: 'Missing values and null',
    examples: [
      {
        title: 'Missing path vs explicit null',
        description: 'A path that matches nothing is skipped; an explicit null is written as null.',
        spec: {
          pathMappings: [
            { source: '$.email', target: '$.contact.email' },
            { source: '$.phone', target: '$.contact.phone' },
            { source: '$.name', target: '$.contact.name' },
          ],
        },
        input: { name: 'Ana', email: null },
      },
      {
        title: 'Gaps keep their place',
        description: 'An element without the field leaves a gap instead of shifting the next ones.',
        spec: {
          pathMappings: [{ source: '$.accounts[*].balance', target: '$.balances[*]' }],
        },
        input: { accounts: [{ balance: 10 }, { id: 'no-balance' }, { balance: 30 }] },
      },
    ],
  },
  {
    name: 'Text',
    examples: [
      {
        title: 'Prefix and suffix',
        description: 'LHS_STRING_CONCAT puts the operand first, RHS_STRING_CONCAT puts it last.',
        spec: {
          pathMappings: [
            {
              source: '$.name',
              target: '$.greeting',
              additionalTransform: { operator: 'LHS_STRING_CONCAT', constantSourceValue: 'Dear ' },
            },
            {
              source: '$.name',
              target: '$.exclaim',
              additionalTransform: { operator: 'RHS_STRING_CONCAT', constantSourceValue: '!' },
            },
          ],
        },
        input: { name: 'Ana' },
      },
      {
        title: 'Join two fields',
        description: 'The operand can be another path of the input.',
        spec: {
          pathMappings: [
            {
              source: '$.phone.area',
              target: '$.phone',
              additionalTransform: { operator: 'RHS_STRING_CONCAT', sourcePath: '$.phone.number' },
            },
          ],
        },
        input: { phone: { area: '(11) ', number: '98765-4321' } },
      },
    ],
  },
  {
    name: 'Numbers',
    examples: [
      {
        title: 'Arithmetic',
        description: 'ADD, RHS_SUB, MUL and RHS_DIV, with a constant or another path.',
        spec: {
          pathMappings: [
            {
              source: '$.price',
              target: '$.plusShipping',
              additionalTransform: { operator: 'ADD', constantSourceValue: 5 },
            },
            {
              source: '$.price',
              target: '$.discounted',
              additionalTransform: { operator: 'RHS_SUB', sourcePath: '$.discount' },
            },
            {
              source: '$.price',
              target: '$.total',
              additionalTransform: { operator: 'MUL', sourcePath: '$.qty' },
            },
            {
              source: '$.price',
              target: '$.perUnit',
              additionalTransform: { operator: 'RHS_DIV', sourcePath: '$.qty' },
            },
          ],
        },
        input: { price: 30, qty: 4, discount: 2.5 },
      },
      {
        title: 'Operand order and big numbers',
        description: 'LHS_ puts the operand first; results stay exact past the size of an Int.',
        spec: {
          pathMappings: [
            {
              source: '$.price',
              target: '$.remaining',
              additionalTransform: { operator: 'LHS_SUB', constantSourceValue: 100 },
            },
            {
              source: '$.qty',
              target: '$.share',
              additionalTransform: { operator: 'LHS_DIV', constantSourceValue: 100 },
            },
            {
              source: '$.big',
              target: '$.doubled',
              additionalTransform: { operator: 'ADD', sourcePath: '$.big' },
            },
          ],
        },
        input: { price: 30, qty: 4, big: 2000000000 },
      },
    ],
  },
  {
    name: 'Boolean',
    examples: [
      {
        title: 'AND, OR, XOR',
        description: 'Combine two flags, or a flag and a constant.',
        spec: {
          pathMappings: [
            {
              source: '$.paid',
              target: '$.done',
              additionalTransform: { operator: 'AND', sourcePath: '$.shipped' },
            },
            {
              source: '$.paid',
              target: '$.started',
              additionalTransform: { operator: 'OR', sourcePath: '$.shipped' },
            },
            {
              source: '$.paid',
              target: '$.changed',
              additionalTransform: { operator: 'XOR', constantSourceValue: true },
            },
          ],
        },
        input: { paid: true, shipped: false },
      },
      {
        title: 'Negate a list of flags',
        description: 'NOT takes no operand; on a filtered list it applies to each element.',
        spec: {
          pathMappings: [
            {
              source: '$.paid',
              target: '$.pending',
              additionalTransform: { operator: 'NOT' },
            },
            {
              source: '$.items[?(@.sku)].inStock',
              target: '$.missing',
              additionalTransform: { operator: 'NOT' },
            },
          ],
        },
        input: {
          paid: true,
          items: [
            { sku: 'A-1', inStock: true },
            { sku: 'B-2', inStock: false },
          ],
        },
      },
    ],
  },
  {
    name: 'Dates',
    examples: [
      {
        title: 'ISO-8601 to epoch milliseconds',
        description: 'TO_EPOCHMILLIS reads an ISO-8601 instant.',
        spec: {
          pathMappings: [
            {
              source: '$.createdAt',
              target: '$.createdAtMillis',
              additionalTransform: { operator: 'TO_EPOCHMILLIS' },
            },
          ],
        },
        input: { createdAt: '2026-01-15T10:30:00Z' },
      },
      {
        title: 'Epoch milliseconds to ISO-8601',
        description: 'TO_ISO8601 writes a UTC instant, for each element of a list too.',
        spec: {
          pathMappings: [
            {
              source: '$.events[*].at',
              target: '$.events[*].when',
              additionalTransform: { operator: 'TO_ISO8601' },
            },
          ],
        },
        input: { events: [{ at: 1768473000000 }, { at: 0 }] },
      },
    ],
  },
  {
    name: 'Errors',
    examples: [
      {
        title: 'Invalid spec',
        description: 'Every problem is reported at once, before anything runs.',
        spec: {
          pathMappings: [
            { source: '$.a', target: '$.b', additionalTransform: { operator: 'FOO' } },
            { source: '$.a', target: '$.c', lookupTable: 'missing' },
            { target: '$.d' },
            { source: '$.items[*].sku', target: '$.x[*].y[*]' },
          ],
        },
        input: { a: 1, items: [{ sku: 'A-1' }] },
      },
      {
        title: 'Valid spec, bad input',
        description: 'The spec is fine, but this input has text where a number is needed.',
        spec: {
          pathMappings: [
            {
              source: '$.price',
              target: '$.total',
              additionalTransform: { operator: 'MUL', sourcePath: '$.qty' },
            },
          ],
        },
        input: { price: '30', qty: 2 },
      },
    ],
  },
];
