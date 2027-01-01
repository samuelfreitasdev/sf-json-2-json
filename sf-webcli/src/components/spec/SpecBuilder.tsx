import { useEffect, useState } from 'react';
import { ArrowDown, ArrowRight, ArrowUp, Copy, Plus, Trash2 } from 'lucide-react';
import { api } from '../../lib/api';
import {
  clean,
  formatLiteral,
  operandFrom,
  parseLiteral,
  valueFrom,
  type ValueFrom,
} from '../../lib/mappingForm';
import type { Mapping, MappingSpec, OperatorInfo } from '../../lib/types';
import { Button } from '../ui/button';
import { Input } from '../ui/input';
import {
  Select,
  SelectContent,
  SelectGroup,
  SelectItem,
  SelectLabel,
  SelectTrigger,
  SelectValue,
} from '../ui/select';
import { ToggleGroup, ToggleGroupItem } from '../ui/toggle-group';

interface SpecBuilderProps {
  spec: MappingSpec;
  onChange: (spec: MappingSpec) => void;
}

const NONE = '__none__';
const TYPE_LABELS: Record<OperatorInfo['type'], string> = {
  TEXT: 'Text',
  NUMBER: 'Numbers',
  WHOLE_NUMBER: 'Whole numbers',
  BOOLEAN: 'Boolean',
};

/**
 * A form for a spec's mappings: one row each, with where its value comes from, where it goes, and
 * its operation and lookup. It edits the same spec as the JSON view; the fields it does not cover
 * (lookup tables, processors) are kept as they are.
 */
export function SpecBuilder({ spec, onChange }: SpecBuilderProps) {
  const operators = useOperators();
  const mappings = spec.mappings ?? [];
  const lookups = Object.keys(spec.lookups ?? {});

  const setMappings = (next: Mapping[]) => onChange({ ...spec, mappings: next });
  const update = (index: number, mapping: Mapping) =>
    setMappings(mappings.map((m, i) => (i === index ? clean(mapping) : m)));
  const move = (index: number, by: number) => {
    const next = [...mappings];
    [next[index], next[index + by]] = [next[index + by], next[index]];
    setMappings(next);
  };

  return (
    <div className="h-full overflow-y-auto bg-card">
      <ol className="divide-y">
        {mappings.map((mapping, index) => (
          <MappingRow
            key={index}
            index={index}
            mapping={mapping}
            operators={operators}
            lookups={lookups}
            onChange={(m) => update(index, m)}
            onMoveUp={index > 0 ? () => move(index, -1) : undefined}
            onMoveDown={index < mappings.length - 1 ? () => move(index, 1) : undefined}
            onDuplicate={() =>
              setMappings([...mappings.slice(0, index + 1), mapping, ...mappings.slice(index + 1)])
            }
            onRemove={() => setMappings(mappings.filter((_, i) => i !== index))}
          />
        ))}
      </ol>
      <div className="flex flex-wrap items-center gap-3 p-3">
        <Button
          variant="outline"
          size="sm"
          onClick={() => setMappings([...mappings, { source: '$.', target: '$.' }])}
        >
          <Plus />
          Add mapping
        </Button>
        {(lookups.length > 0 || !!spec.preProcessors?.length || !!spec.postProcessors?.length) && (
          <span className="text-xs text-muted-foreground">
            Lookup tables and processors are edited in the JSON view for now.
          </span>
        )}
      </div>
    </div>
  );
}

interface MappingRowProps {
  index: number;
  mapping: Mapping;
  operators: OperatorInfo[];
  lookups: string[];
  onChange: (mapping: Mapping) => void;
  onMoveUp?: () => void;
  onMoveDown?: () => void;
  onDuplicate: () => void;
  onRemove: () => void;
}

function MappingRow({
  index,
  mapping,
  operators,
  lookups,
  onChange,
  onMoveUp,
  onMoveDown,
  onDuplicate,
  onRemove,
}: MappingRowProps) {
  const from = valueFrom(mapping);
  const operation = mapping.operation ?? null;
  const operator = operators.find((o) => o.name === operation?.operator);
  // An operator the engine does not list (a typo, or one of another engine) still shows.
  const unknownOperator = operation?.operator && !operator ? operation.operator : null;

  const setFrom = (next: ValueFrom) =>
    onChange(
      next === 'path'
        ? { ...mapping, source: '$.', constant: undefined }
        : { ...mapping, source: undefined, constant: '' },
    );

  const setOperator = (name: string) =>
    onChange({
      ...mapping,
      operation: name === NONE ? null : { ...(operation ?? {}), operator: name },
    });

  return (
    <li className="group space-y-2 px-3 py-3" aria-label={`Mapping ${index}`}>
      <div className="flex items-center gap-2">
        <span className="w-7 shrink-0 text-right font-mono text-xs text-muted-foreground">
          #{index}
        </span>
        <SourceToggle value={from} onChange={setFrom} label="Value from" />
        {from === 'path' ? (
          <PathInput
            value={mapping.source ?? ''}
            onChange={(source) => onChange({ ...mapping, source })}
            label={`Mapping ${index} source path`}
            placeholder="$.order.id"
          />
        ) : (
          <Input
            value={formatLiteral(mapping.constant)}
            onChange={(e) => onChange({ ...mapping, constant: parseLiteral(e.target.value) })}
            aria-label={`Mapping ${index} constant`}
            placeholder="BRL, 10, true"
            className="h-8 min-w-0 flex-1 font-mono text-xs"
          />
        )}
        <ArrowRight className="size-4 shrink-0 text-muted-foreground" aria-hidden />
        <PathInput
          value={mapping.target}
          onChange={(target) => onChange({ ...mapping, target })}
          label={`Mapping ${index} target path`}
          placeholder="$.invoice.number"
        />
        <div className="flex shrink-0 items-center opacity-60 transition-opacity group-focus-within:opacity-100 group-hover:opacity-100">
          <RowAction label="Move up" onClick={onMoveUp}>
            <ArrowUp />
          </RowAction>
          <RowAction label="Move down" onClick={onMoveDown}>
            <ArrowDown />
          </RowAction>
          <RowAction label="Duplicate" onClick={onDuplicate}>
            <Copy />
          </RowAction>
          <RowAction label="Remove" onClick={onRemove}>
            <Trash2 />
          </RowAction>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-2 pl-9">
        {mapping.operations ? (
          <span className="text-xs text-muted-foreground">
            {mapping.operations.map((o) => o.operator).join(' → ')} (edited in the JSON view)
          </span>
        ) : (
          <Select value={operation?.operator ?? NONE} onValueChange={setOperator}>
            <SelectTrigger className="h-8 w-44 text-xs" aria-label={`Mapping ${index} operation`}>
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value={NONE}>No operation</SelectItem>
              {unknownOperator && <SelectItem value={unknownOperator}>{unknownOperator}</SelectItem>}
              {groupByType(operators).map(([type, list]) => (
                <SelectGroup key={type}>
                  <SelectLabel>{TYPE_LABELS[type]}</SelectLabel>
                  {list.map((o) => (
                    <SelectItem key={o.name} value={o.name}>
                      {o.name}
                    </SelectItem>
                  ))}
                </SelectGroup>
              ))}
            </SelectContent>
          </Select>
        )}

        {operation && !operator?.unary && (
          <>
            <SourceToggle
              value={operandFrom(mapping)}
              onChange={(next) =>
                onChange({
                  ...mapping,
                  operation:
                    next === 'path'
                      ? { operator: operation.operator, operandPath: '$.' }
                      : { operator: operation.operator, operand: '' },
                })
              }
              label="Operand from"
            />
            {operandFrom(mapping) === 'path' ? (
              <PathInput
                value={operation.operandPath ?? ''}
                onChange={(operandPath) =>
                  onChange({ ...mapping, operation: { ...operation, operandPath } })
                }
                label={`Mapping ${index} operand path`}
                placeholder="$.order.quantity"
              />
            ) : (
              <Input
                value={formatLiteral(operation.operand)}
                onChange={(e) =>
                  onChange({
                    ...mapping,
                    operation: { ...operation, operand: parseLiteral(e.target.value) },
                  })
                }
                aria-label={`Mapping ${index} operand`}
                placeholder="operand: 10, ' - '"
                className="h-8 w-40 font-mono text-xs"
              />
            )}
          </>
        )}

        <Select
          value={mapping.lookup ?? NONE}
          onValueChange={(name) =>
            onChange({ ...mapping, lookup: name === NONE ? undefined : name })
          }
        >
          <SelectTrigger className="h-8 w-40 text-xs" aria-label={`Mapping ${index} lookup`}>
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={NONE}>No lookup</SelectItem>
            {[...new Set([...lookups, ...(mapping.lookup ? [mapping.lookup] : [])])].map(
              (name) => (
                <SelectItem key={name} value={name}>
                  lookup {name}
                </SelectItem>
              ),
            )}
          </SelectContent>
        </Select>
      </div>
    </li>
  );
}

/** Path or constant (value), for where a value comes from. */
function SourceToggle({
  value,
  onChange,
  label,
}: {
  value: ValueFrom;
  onChange: (value: ValueFrom) => void;
  label: string;
}) {
  return (
    <ToggleGroup
      type="single"
      variant="outline"
      size="sm"
      value={value}
      onValueChange={(next) => next && onChange(next as ValueFrom)}
      aria-label={label}
      className="shrink-0"
    >
      <ToggleGroupItem value="path" className="px-2 text-xs">
        Path
      </ToggleGroupItem>
      <ToggleGroupItem value="constant" className="px-2 text-xs">
        Value
      </ToggleGroupItem>
    </ToggleGroup>
  );
}

function PathInput({
  value,
  onChange,
  label,
  placeholder,
}: {
  value: string;
  onChange: (value: string) => void;
  label: string;
  placeholder: string;
}) {
  return (
    <Input
      value={value}
      onChange={(e) => onChange(e.target.value)}
      aria-label={label}
      placeholder={placeholder}
      spellCheck={false}
      className="h-8 min-w-0 flex-1 font-mono text-xs"
    />
  );
}

function RowAction({
  label,
  onClick,
  children,
}: {
  label: string;
  onClick?: () => void;
  children: React.ReactNode;
}) {
  return (
    <Button
      variant="ghost"
      size="icon"
      className="size-7"
      onClick={onClick}
      disabled={!onClick}
      aria-label={label}
      title={label}
    >
      {children}
    </Button>
  );
}

function groupByType(operators: OperatorInfo[]) {
  const groups = new Map<OperatorInfo['type'], OperatorInfo[]>();
  for (const operator of operators) {
    groups.set(operator.type, [...(groups.get(operator.type) ?? []), operator]);
  }
  return [...groups.entries()];
}

let operatorsRequest: Promise<OperatorInfo[]> | null = null;

/** The engine's operators, fetched once per page load. */
function useOperators() {
  const [operators, setOperators] = useState<OperatorInfo[]>([]);
  useEffect(() => {
    operatorsRequest ??= api.operators().catch(() => {
      operatorsRequest = null;
      return [];
    });
    operatorsRequest.then(setOperators);
  }, []);
  return operators;
}
