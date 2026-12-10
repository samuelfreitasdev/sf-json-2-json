// Ready-made specs with the result each one gives (`expected` output, or the `expectedErrors`
// codes of the error examples). debuggerExamples.json holds the Debugger's Examples menu, one
// group per topic; operationExamples.json holds one example per operator for the documentation.
// sf-app's WebClientExamplesTest runs them all on the engine, so they cannot drift.
import groups from './debuggerExamples.json';
import operationGroups from './operationExamples.json';

export interface DebuggerExample {
  title: string;
  description: string;
  spec: object;
  input: unknown;
  expected?: unknown;
  expectedErrors?: string[];
}

export interface ExampleGroup {
  name: string;
  description?: string;
  examples: DebuggerExample[];
}

export const EXAMPLE_GROUPS: ExampleGroup[] = groups;
export const OPERATION_GROUPS: ExampleGroup[] = operationGroups;

/** The examples of the named Debugger groups, in order; a name that is not there is a bug. */
export function examplesOf(...names: string[]): DebuggerExample[] {
  return names.flatMap((name) => {
    const group = EXAMPLE_GROUPS.find((g) => g.name === name);
    if (!group) throw new Error(`No example group named '${name}'`);
    return group.examples;
  });
}

/** Every Debugger example, in menu order. */
export const ALL_EXAMPLES: DebuggerExample[] = EXAMPLE_GROUPS.flatMap((g) => g.examples);

/** The name an example is saved under: its title in kebab case, "invoice-from-an-order". */
export function exampleSpecName(example: DebuggerExample) {
  return example.title
    .toLowerCase()
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
}

/** The example a saved spec was made from, by its name. */
export function exampleNamed(name: string) {
  return ALL_EXAMPLES.find((example) => exampleSpecName(example) === name);
}
