import { exampleNamed } from '../components/pages/debuggerExamples';
import { pretty } from './json';

const KEY = 'debugger.inputs';
/** How many specs' inputs are kept; the ones used longest ago go first. */
const KEPT = 50;

type Inputs = Record<string, string>;

const read = (): Inputs => {
  try {
    return JSON.parse(localStorage.getItem(KEY) ?? '{}') as Inputs;
  } catch {
    return {};
  }
};

/**
 * The input to debug a saved spec with: the one last written for it in the Debugger, else the
 * input of the example it was made from; undefined when there is neither.
 */
export function inputFor(name: string): string | undefined {
  const remembered = read()[name];
  if (remembered !== undefined) return remembered;
  const example = exampleNamed(name);
  return example ? pretty(example.input) : undefined;
}

/** Keeps [input] as the one to debug the saved spec [name] with next time, in this browser. */
export function rememberInput(name: string, input: string) {
  const { [name]: _, ...others } = read();
  const kept = Object.entries({ ...others, [name]: input }).slice(-KEPT);
  localStorage.setItem(KEY, JSON.stringify(Object.fromEntries(kept)));
}
