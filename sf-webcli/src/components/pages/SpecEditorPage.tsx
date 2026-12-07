import { useEffect, useState } from 'react';
import { Spec } from '../../lib/types';
import { api } from '../../lib/api';
import { Button } from '../ui/button';
import { Input } from '../ui/input';
import { Label } from '../ui/label';
import { Textarea } from '../ui/textarea';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../ui/card';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../ui/select';
import { Alert, AlertDescription } from '../ui/alert';
import { Save, AlertCircle, Bug } from 'lucide-react';
import { toast } from 'sonner@2.0.3';

interface SpecEditorPageProps {
  specName?: string;
  onSaved?: (name: string) => void;
  onDebug?: (name: string) => void;
}

const NEW = '__new__';
const EMPTY_SPEC = { pathMappings: [{ source: '$.a', target: '$.b' }] };

export function SpecEditorPage({ specName, onSaved, onDebug }: SpecEditorPageProps) {
  const [specs, setSpecs] = useState<Spec[]>([]);
  const [selected, setSelected] = useState(specName ?? '');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [specJson, setSpecJson] = useState(JSON.stringify(EMPTY_SPEC, null, 2));
  const [history, setHistory] = useState<Spec[]>([]);

  const jsonError = (() => {
    try {
      JSON.parse(specJson);
      return null;
    } catch (error) {
      return error instanceof Error ? error.message : 'Invalid JSON';
    }
  })();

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
        setSelected(summary.name);
        setName(summary.name);
        setDescription(active?.description ?? '');
        setSpecJson(JSON.stringify(active?.specification ?? EMPTY_SPEC, null, 2));
        setHistory(summary.specifications);
      })
      .catch((error) => toast.error(error.message));

  const startNew = () => {
    setSelected('');
    setName('');
    setDescription('');
    setSpecJson(JSON.stringify(EMPTY_SPEC, null, 2));
    setHistory([]);
  };

  const handleSave = async () => {
    if (!name.trim()) {
      toast.error('Please enter a spec name');
      return;
    }
    const body = { name: name.trim(), description, specification: JSON.parse(specJson) };
    try {
      if (selected) {
        await api.update(body);
        toast.success('Saved as a new version');
      } else {
        await api.create(body);
        toast.success('Spec created');
      }
      await loadSpec(body.name);
      await refreshList();
      onSaved?.(body.name);
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Could not save the spec');
    }
  };

  return (
    <div className="p-6 max-w-6xl mx-auto">
      <div className="mb-6">
        <Label htmlFor="spec-select">Spec to edit</Label>
        <Select
          value={selected || NEW}
          onValueChange={(value) => (value === NEW ? startNew() : loadSpec(value))}
        >
          <SelectTrigger id="spec-select">
            <SelectValue placeholder="Create new or select existing spec" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value={NEW}>Create New Spec</SelectItem>
            {specs.map((spec) => (
              <SelectItem key={spec.name} value={spec.name}>
                {spec.name}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Spec Details</CardTitle>
              <CardDescription>
                {selected
                  ? 'Saving creates a new version and makes it the active one'
                  : 'The name identifies the spec and cannot change later'}
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div>
                <Label htmlFor="name">Name</Label>
                <Input
                  id="name"
                  value={name}
                  disabled={!!selected}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="order-to-invoice"
                />
              </div>
              <div>
                <Label htmlFor="description">Description</Label>
                <Textarea
                  id="description"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Describe what this spec does..."
                  maxLength={500}
                  rows={3}
                />
              </div>
            </CardContent>
          </Card>

          {history.length > 0 && (
            <Card>
              <CardHeader>
                <CardTitle>Versions</CardTitle>
                <CardDescription>Newest first; load one to edit it again</CardDescription>
              </CardHeader>
              <CardContent className="space-y-2">
                {history.map((version) => (
                  <button
                    key={version.version}
                    onClick={() =>
                      setSpecJson(JSON.stringify(version.specification, null, 2))
                    }
                    className="w-full text-left px-3 py-2 rounded-md hover:bg-accent"
                  >
                    v{version.version}
                    {version.isActive && ' (active)'}
                    {version.createdAt &&
                      ` · ${new Date(version.createdAt).toLocaleString()}`}
                    {version.description && (
                      <span className="block text-muted-foreground">{version.description}</span>
                    )}
                  </button>
                ))}
              </CardContent>
            </Card>
          )}
        </div>

        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle>Specification</CardTitle>
              <CardDescription>
                Path mappings, lookup tables and operations; see Documentation
              </CardDescription>
            </CardHeader>
            <CardContent>
              <Textarea
                aria-label="Specification"
                value={specJson}
                onChange={(e) => setSpecJson(e.target.value)}
                rows={22}
                className="font-mono"
              />
              {jsonError && (
                <Alert variant="destructive" className="mt-4">
                  <AlertCircle className="h-4 w-4" />
                  <AlertDescription>{jsonError}</AlertDescription>
                </Alert>
              )}
            </CardContent>
          </Card>

          <div className="flex gap-2">
            <Button onClick={handleSave} className="flex-1" disabled={!!jsonError}>
              <Save className="w-4 h-4 mr-2" />
              {selected ? 'Save New Version' : 'Create Spec'}
            </Button>
            {selected && onDebug && (
              <Button variant="outline" onClick={() => onDebug(selected)}>
                <Bug className="w-4 h-4 mr-2" />
                Debug
              </Button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
