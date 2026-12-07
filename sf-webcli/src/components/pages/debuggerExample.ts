// The example from the README: a lookup, a constant, a concatenation and a per-item product.
export const EXAMPLE_SPEC = {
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
};

export const EXAMPLE_INPUT = {
  order: {
    id: 'ORD-1',
    status: 'P',
    customer: { first: 'Ana' },
    items: [
      { sku: 'A-1', price: 30.0, qty: 2 },
      { sku: 'B-2', price: 100.0, qty: 1 },
    ],
  },
};
