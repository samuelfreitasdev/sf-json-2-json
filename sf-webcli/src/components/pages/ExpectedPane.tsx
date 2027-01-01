import { ClipboardCheck } from 'lucide-react';
import { Hinted } from '../Hinted';
import type { Difference } from '../../lib/jsonDiff';
import { JsonPane } from '../json/JsonPane';
import type { PathHighlight } from '../json/highlight';
import { Badge } from '../ui/badge';
import { CloseButton } from './CollapsiblePane';
import { Button } from '../ui/button';

interface ExpectedPaneProps {
  value: string;
  onChange: (value: string) => void;
  /** The differences from the current output; null when there is nothing to compare yet. */
  differences: Difference[] | null;
  /** Copies the current output here, when there is one. */
  onUseOutput?: () => void;
  onClose: () => void;
}

/** The output the spec should give, compared with the one it gave. */
export function ExpectedPane({
  value,
  onChange,
  differences,
  onUseOutput,
  onClose,
}: ExpectedPaneProps) {
  const badge =
    differences === null ? null : differences.length === 0 ? (
      <Badge className="border-transparent bg-success/15 text-success">Matches</Badge>
    ) : (
      <Badge
        className="border-transparent bg-destructive/15 text-destructive"
        title={summary(differences)}
      >
        {differences.length} {differences.length === 1 ? 'difference' : 'differences'}
      </Badge>
    );

  return (
    <JsonPane
      title="Expected"
      hint="what the output should be"
      value={value}
      onChange={onChange}
      placeholder="Paste the output you expect, or use the current one"
      trailing={<CloseButton title="Expected" onClick={onClose} />}
      actions={
        <>
          {badge}
          {onUseOutput && (
            <Hinted hint="Use the current output as the expected one">
              <Button
                variant="ghost"
                size="sm"
                className="h-7 px-2 text-xs"
                onClick={onUseOutput}
              >
                <ClipboardCheck />
                Use output
              </Button>
            </Hinted>
          )}
        </>
      }
      status={differences?.length ? <span>{summary(differences)}</span> : undefined}
      highlights={marks(differences, 'unexpected')}
    />
  );
}

/** The paths to mark on one side: every difference but the ones only the other side has. */
export function marks(differences: Difference[] | null, otherSide: Difference['kind']) {
  return (differences ?? [])
    .filter((d) => d.kind !== otherSide)
    .map((d): PathHighlight => ({ path: d.path, kind: 'diff' }));
}

/** "2 changed, 1 missing, 1 not expected". */
function summary(differences: Difference[]) {
  const count = (kind: Difference['kind']) => differences.filter((d) => d.kind === kind).length;
  return [
    count('changed') && `${count('changed')} changed`,
    count('missing') && `${count('missing')} missing`,
    count('unexpected') && `${count('unexpected')} not expected`,
  ]
    .filter(Boolean)
    .join(', ');
}
