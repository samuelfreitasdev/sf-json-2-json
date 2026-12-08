// Ready-made specs for the Debugger, one group per section of the spec reference and the
// operations page. They live in debuggerExamples.json with the result each one gives
// (`expected` output, or the `expectedErrors` codes of the two error examples), and
// sf-app's DebuggerExamplesTest runs them all on the engine, so they cannot drift.
import groups from './debuggerExamples.json';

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

export const EXAMPLE_GROUPS: ExampleGroup[] = groups;
