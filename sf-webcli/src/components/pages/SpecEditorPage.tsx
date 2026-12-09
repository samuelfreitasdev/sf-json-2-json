import { useEffect, useRef, useState } from 'react';
import { Bug, Loader2, Save } from 'lucide-react';
import { toast } from 'sonner@2.0.3';
import { Spec, TransformationModel } from '../../lib/types';
import { api } from '../../lib/api';
import { parseJson, pretty } from '../../lib/json';
import { timeAgo } from '../../lib/time';
import { cn } from '../ui/utils';
import { Button } from '../ui/button';
import { Badge } from '../ui/badge';
import { Input } from '../ui/input';
import { Label } from '../ui/label';
import { Textarea } from '../ui/textarea';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../ui/select';
import { JsonPane } from '../json/JsonPane';
import { PageHeader } from '../PageHeader';

interface SpecEditorPageProps {
  specName?: string;
  onDebug?: (name: string) => void;
}

const NEW = '__new__';
const EMPTY_SPEC = pretty({ pathMappings: [{ source: '$.a', target: '$.b' }] });
const isMac = typeof navigator !== 'undefined' && /Mac/.test(navigator.platform);

export function SpecEditorPage({ specName, onDebug }: SpecEditorPageProps) {
  const [specs, setSpecs] = useState<Spec[]>([]);
  const [selected, setSelected] = useState(specName ?? '');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [specJson, setSpecJson] = useState(EMPTY_SPEC);
  const [history, setHistory] = useState<Spec[]>([]);
  const [viewing, setViewing] = useState<number | null>(null);
  const [saved, setSaved] = useState({ description: '', specJson: EMPTY_SPEC });
  const [saving, setSaving] = useState(false);

  const parsed = parseJson(specJson);
  const dirty = description !== saved.description || specJson !== saved.specJson;
  const canSave = parsed.ok && !!name.trim() && (dirty || !selected) && !saving;

  const refreshList = () =>
    api
      .list()
      .then((page) => setSpecs(page.content))
      .catch((error) => toast.error(`Could not load specs: ${error.message}`));

  useEffect(() => {
    refreshList();
  }, []);

  useEffect(() => {
    if (specName) loadSpec(specName);
  }, [specName]);

  const loadSpec = (specToLoad: string) =>
    api
      .get(specToLoad)
      .then((summary) => {
        const active = summary.specifications.find((s) => s.isActive);
        const json = pretty(active?.specification ?? { pathMappings: [] });
        setSelected(summary.name);
        setName(summary.name);
        setDescription(active?.description ?? '');
        setSpecJson(json);
        setSaved({ description: active?.description ?? '', specJson: json });
        setHistory(summary.specifications);
        setViewing(active?.version ?? null);
      })
      .catch((error) => toast.error(error.message));

  const startNew = () => {
    setSelected('');
    setName('');
    setDescription('');
    setSpecJson(EMPTY_SPEC);
    setSaved({ description: '', specJson: EMPTY_SPEC });
    setHistory([]);
    setViewing(null);
  };

  const handleSave = async () => {
    if (!canSave || !parsed.ok) return;
    const body = {
      name: name.trim(),
      description,
      specification: parsed.value as TransformationModel,
    };
    setSaving(true);
    try {
      if (selected) {
        await api.update(body);
        toast.success(`Saved ${body.name} as a new version`);
      } else {
        await api.create(body);
        toast.success(`Created ${body.name}`);
      }
      await loadSpec(body.name);
      await refreshList();
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Could not save the spec');
    } finally {
      setSaving(false);
    }
  };

  // Cmd/Ctrl + S saves.
  const saveRef = useRef(handleSave);
  saveRef.current = handleSave;
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 's') {
        event.preventDefault();
        saveRef.current();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  const model = parsed.ok ? (parsed.value as Partial<TransformationModel>) : null;

  return (
    <div className="flex h-full min-h-0 flex-col overflow-y-auto lg:overflow-hidden">
      <PageHeader
        title={selected ? selected : 'New spec'}
        description={
          selected
            ? 'Saving creates a new version and makes it the active one.'
            : 'Give it a name and a first set of mappings.'
        }
      >
        {dirty && selected && (
          <Badge variant="outline" className="gap-1.5 text-muted-foreground">
            <span className="size-1.5 rounded-full bg-[oklch(0.75_0.16_70)]" />
            Unsaved changes
          </Badge>
        )}
        <Select
          value={selected || NEW}
          onValueChange={(value) => (value === NEW ? startNew() : loadSpec(value))}
        >
          <SelectTrigger className="h-8 w-52" aria-label="Spec to edit">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={NEW}>New spec</SelectItem>
            {specs.map((spec) => (
              <SelectItem key={spec.name} value={spec.name}>
                {spec.name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        {selected && onDebug && (
          <Button variant="outline" size="sm" onClick={() => onDebug(selected)}>
            <Bug />
            Debug
          </Button>
        )}
        <Button size="sm" onClick={handleSave} disabled={!canSave}>
          {saving ? <Loader2 className="animate-spin" /> : <Save />}
          {selected ? 'Save version' : 'Create'}
          <kbd className="ml-1 rounded bg-primary-foreground/15 px-1.5 font-sans text-[11px]">
            {isMac ? '⌘' : 'Ctrl'} S
          </kbd>
        </Button>
      </PageHeader>

      <div className="flex min-h-0 flex-1 flex-col gap-3 px-3 pb-3 lg:flex-row">
        <div className="h-[480px] shrink-0 overflow-hidden rounded-xl border shadow-sm lg:h-auto lg:flex-1">
          <JsonPane
            title="Specification"
            hint={viewing && history[0]?.version !== viewing ? `showing v${viewing}` : undefined}
            value={specJson}
            onChange={setSpecJson}
          />
        </div>

        <aside className="flex shrink-0 flex-col gap-3 lg:w-80 lg:overflow-y-auto">
          <Panel title="Details">
            <div className="space-y-2">
              <Label htmlFor="name" className="text-xs text-muted-foreground">
                Name
              </Label>
              <Input
                id="name"
                value={name}
                disabled={!!selected}
                onChange={(e) => setName(e.target.value)}
                placeholder="order-to-invoice"
                className="font-mono"
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="description" className="text-xs text-muted-foreground">
                Description
              </Label>
              <Textarea
                id="description"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="What does this spec turn into what?"
                maxLength={500}
                rows={3}
              />
            </div>
            {model && (
              <dl className="grid grid-cols-2 gap-2 pt-1">
                <Stat label="Mappings" value={model.pathMappings?.length ?? 0} />
                <Stat label="Lookup tables" value={model.lookupTables?.length ?? 0} />
              </dl>
            )}
          </Panel>

          {history.length > 0 && (
            <Panel title="Versions" hint="click one to load it">
              <ol className="relative space-y-0.5 before:absolute before:top-3 before:bottom-3 before:left-[11px] before:w-px before:bg-border">
                {history.map((version) => (
                  <li key={version.version}>
                    <button
                      onClick={() => {
                        setSpecJson(pretty(version.specification));
                        setViewing(version.version);
                      }}
                      className={cn(
                        'relative flex w-full items-start gap-3 rounded-md py-1.5 pr-2 text-left transition-colors hover:bg-accent',
                        viewing === version.version && 'bg-accent',
                      )}
                    >
                      <span
                        className={cn(
                          'relative z-10 mt-1.5 ml-[7px] size-2.5 shrink-0 rounded-full ring-2 ring-card',
                          version.isActive ? 'bg-primary' : 'bg-muted-foreground/40',
                        )}
                      />
                      <span className="min-w-0 flex-1">
                        <span className="flex items-center gap-2 text-sm font-medium">
                          v{version.version}
                          {version.isActive && (
                            <Badge className="h-4 border-transparent bg-primary/15 px-1.5 text-[10px] text-primary">
                              active
                            </Badge>
                          )}
                          {version.createdAt && (
                            <span
                              className="ml-auto text-xs font-normal text-muted-foreground"
                              title={new Date(version.createdAt).toLocaleString()}
                            >
                              {timeAgo(version.createdAt)}
                            </span>
                          )}
                        </span>
                        {version.description && (
                          <span className="block truncate text-xs text-muted-foreground">
                            {version.description}
                          </span>
                        )}
                      </span>
                    </button>
                  </li>
                ))}
              </ol>
            </Panel>
          )}
        </aside>
      </div>
    </div>
  );
}

function Panel({
  title,
  hint,
  children,
}: {
  title: string;
  hint?: string;
  children: React.ReactNode;
}) {
  return (
    <section className="rounded-xl border bg-card shadow-sm">
      <header className="flex h-11 items-center gap-2 border-b px-4">
        <h2 className="text-sm font-semibold">{title}</h2>
        {hint && <span className="text-xs text-muted-foreground">{hint}</span>}
      </header>
      <div className="space-y-4 p-4">{children}</div>
    </section>
  );
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-lg bg-muted/60 px-3 py-2">
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="text-lg font-semibold tabular-nums">{value}</dd>
    </div>
  );
}
