import { useEffect, useState } from 'react';
import {
  ArrowRightLeft,
  Bug,
  Copy,
  FilePlus2,
  Layers,
  MoreHorizontal,
  Plus,
  Search,
  Sparkles,
  Table2,
  Trash2,
} from 'lucide-react';
import { toast } from 'sonner@2.0.3';
import { Hinted } from '../Hinted';
import { Spec } from '../../lib/types';
import { api, ApiError } from '../../lib/api';
import { timeAgo } from '../../lib/time';
import { Button } from '../ui/button';
import { Input } from '../ui/input';
import { Label } from '../ui/label';
import { Textarea } from '../ui/textarea';
import { Skeleton } from '../ui/skeleton';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '../ui/alert-dialog';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '../ui/dialog';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '../ui/dropdown-menu';
import { PageHeader } from '../PageHeader';

interface SpecsListPageProps {
  onEditSpec: (name: string) => void;
  onDebugSpec: (name: string) => void;
}

const fail = (error: unknown) => toast.error(error instanceof Error ? error.message : String(error));

export function SpecsListPage({ onEditSpec, onDebugSpec }: SpecsListPageProps) {
  const [specs, setSpecs] = useState<Spec[] | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [specToDelete, setSpecToDelete] = useState<string | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const [newName, setNewName] = useState('');
  const [newDescription, setNewDescription] = useState('');
  const [addingExamples, setAddingExamples] = useState(false);

  // The API searches names, ignoring case.
  useEffect(() => {
    const timer = setTimeout(loadSpecs, 150);
    return () => clearTimeout(timer);
  }, [searchQuery]);

  const loadSpecs = () =>
    api
      .list(searchQuery)
      .then((page) => setSpecs(page.content))
      .catch(fail);

  const confirmDelete = async () => {
    if (!specToDelete) return;
    try {
      await api.remove(specToDelete);
      toast.success(`Deleted ${specToDelete}`);
      await loadSpecs();
    } catch (error) {
      fail(error);
    }
    setSpecToDelete(null);
  };

  const handleCreate = async () => {
    const name = newName.trim();
    if (!name) return toast.error('Please enter a spec name');
    try {
      await api.create({ name, description: newDescription, specification: { mappings: [] } });
      toast.success(`Created ${name}`);
      setCreateOpen(false);
      setNewName('');
      setNewDescription('');
      onEditSpec(name);
    } catch (error) {
      fail(error);
    }
  };

  /**
   * Saves each Debugger example as a spec named after it, so the Debugger has its input. Names
   * already taken are left alone, and examples the API rejects (an invalid spec) are skipped.
   */
  const addExamples = async () => {
    setAddingExamples(true);
    // Loaded here, so the list itself does not download the examples.
    const { ALL_EXAMPLES, exampleSpecName } = await import('./debuggerExamples');
    let added = 0;
    let existing = 0;
    const rejected: string[] = [];
    for (const example of ALL_EXAMPLES) {
      try {
        await api.create({
          name: exampleSpecName(example),
          description: example.description,
          specification: example.spec as Spec['specification'],
        });
        added++;
      } catch (error) {
        if (error instanceof ApiError && error.status === 409) existing++;
        else rejected.push(example.title);
      }
    }
    setAddingExamples(false);
    const notes = [
      existing && `${existing} already saved`,
      rejected.length && `not saved, invalid on purpose: ${rejected.join(', ')}`,
    ].filter(Boolean);
    toast.success(`Added ${added} example ${added === 1 ? 'spec' : 'specs'}`, {
      description: notes.join('; ') || undefined,
    });
    await loadSpecs();
  };

  const handleDuplicate = async (spec: Spec) => {
    try {
      await api.create({
        name: `${spec.name}-copy`,
        description: spec.description,
        specification: spec.specification,
      });
      toast.success(`Duplicated as ${spec.name}-copy`);
      await loadSpecs();
    } catch (error) {
      fail(error);
    }
  };

  return (
    <div className="h-full overflow-y-auto">
      <PageHeader
        title="Specs"
        description={
          specs ? `${specs.length} ${specs.length === 1 ? 'spec' : 'specs'}, newest version of each` : ' '
        }
      >
        <div className="relative">
          <Search className="pointer-events-none absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            aria-label="Search specs"
            placeholder="Search by name…"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="h-8 w-64 pl-8"
          />
        </div>
        <Hinted hint="Save the Debugger's examples as specs, each with its input">
          <Button
            variant="outline"
            size="sm"
            onClick={addExamples}
            disabled={addingExamples}
          >
            <Sparkles />
            {addingExamples ? 'Adding…' : 'Add examples'}
          </Button>
        </Hinted>
        <Button size="sm" onClick={() => setCreateOpen(true)}>
          <Plus />
          New spec
        </Button>
      </PageHeader>

      <div className="px-6 pb-8">
        {specs === null ? (
          <div className="grid grid-cols-[repeat(auto-fill,minmax(min(300px,100%),1fr))] gap-4">
            {[0, 1, 2].map((i) => (
              <Skeleton key={i} className="h-44 rounded-xl" />
            ))}
          </div>
        ) : specs.length === 0 ? (
          <EmptyState
            searching={!!searchQuery}
            onCreate={() => setCreateOpen(true)}
            onAddExamples={addExamples}
          />
        ) : (
          <div className="grid grid-cols-[repeat(auto-fill,minmax(min(300px,100%),1fr))] gap-4">
            {specs.map((spec) => (
              <SpecCard
                key={spec.name}
                spec={spec}
                onEdit={() => onEditSpec(spec.name)}
                onDebug={() => onDebugSpec(spec.name)}
                onDuplicate={() => handleDuplicate(spec)}
                onDelete={() => setSpecToDelete(spec.name)}
              />
            ))}
          </div>
        )}
      </div>

      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>New spec</DialogTitle>
            <DialogDescription>
              The name identifies the spec and cannot change later.
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="name">Name</Label>
              <Input
                id="name"
                value={newName}
                onChange={(e) => setNewName(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && handleCreate()}
                placeholder="order-to-invoice"
                className="font-mono"
                autoFocus
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="description">Description</Label>
              <Textarea
                id="description"
                value={newDescription}
                onChange={(e) => setNewDescription(e.target.value)}
                placeholder="What does this spec turn into what?"
                rows={3}
              />
            </div>
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setCreateOpen(false)}>
              Cancel
            </Button>
            <Button onClick={handleCreate}>Create and edit</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <AlertDialog open={!!specToDelete} onOpenChange={(open) => !open && setSpecToDelete(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Delete {specToDelete}?</AlertDialogTitle>
            <AlertDialogDescription>
              Every version of this spec is deleted. This cannot be undone.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Cancel</AlertDialogCancel>
            <AlertDialogAction
              onClick={confirmDelete}
              className="bg-destructive text-destructive-foreground hover:bg-destructive/90"
            >
              Delete
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}

interface SpecCardProps {
  spec: Spec;
  onEdit: () => void;
  onDebug: () => void;
  onDuplicate: () => void;
  onDelete: () => void;
}

function SpecCard({ spec, onEdit, onDebug, onDuplicate, onDelete }: SpecCardProps) {
  const mappings = spec.specification.mappings.length;
  const lookups = Object.keys(spec.specification.lookups ?? {}).length;

  return (
    <article className="group flex flex-col rounded-xl border bg-card p-4 shadow-xs transition-all hover:border-primary/40 hover:shadow-md">
      <div className="flex items-start gap-3">
        <div className="grid size-9 shrink-0 place-items-center rounded-lg bg-primary/10 text-primary">
          <ArrowRightLeft className="size-4" />
        </div>
        <div className="min-w-0 flex-1">
          <button
            onClick={onEdit}
            className="block max-w-full truncate text-left font-mono text-sm font-semibold hover:text-primary focus-visible:underline focus-visible:outline-none"
          >
            {spec.name}
          </button>
          <p className="mt-0.5 line-clamp-2 min-h-10 text-sm text-muted-foreground">
            {spec.description || 'No description'}
          </p>
        </div>
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button
              variant="ghost"
              size="icon"
              aria-label={`More actions for ${spec.name}`}
              className="size-7 text-muted-foreground"
            >
              <MoreHorizontal />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            <DropdownMenuItem onClick={onDuplicate}>
              <Copy />
              Duplicate
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuItem variant="destructive" onClick={onDelete}>
              <Trash2 />
              Delete
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>

      <div className="mt-4 flex flex-wrap gap-1.5">
        <Chip>v{spec.version}</Chip>
        <Chip icon={<Layers />}>
          {mappings} {mappings === 1 ? 'mapping' : 'mappings'}
        </Chip>
        {lookups > 0 && (
          <Chip icon={<Table2 />}>
            {lookups} {lookups === 1 ? 'lookup' : 'lookups'}
          </Chip>
        )}
      </div>

      <div className="mt-4 flex items-center gap-2 border-t pt-3">
        <span
          className="text-xs text-muted-foreground"
          title={spec.createdAt ? new Date(spec.createdAt).toLocaleString() : undefined}
        >
          {spec.createdAt ? `Saved ${timeAgo(spec.createdAt)}` : 'Not saved yet'}
        </span>
        <div className="ml-auto flex gap-1.5">
          <Button variant="outline" size="sm" className="h-7" onClick={onDebug}>
            <Bug />
            Debug
          </Button>
          <Button variant="secondary" size="sm" className="h-7" onClick={onEdit}>
            Edit
          </Button>
        </div>
      </div>
    </article>
  );
}

function Chip({ icon, children }: { icon?: React.ReactNode; children: React.ReactNode }) {
  return (
    <span className="inline-flex h-6 items-center gap-1 rounded-md bg-muted px-2 text-xs font-medium text-muted-foreground [&_svg]:size-3">
      {icon}
      {children}
    </span>
  );
}

function EmptyState({
  searching,
  onCreate,
  onAddExamples,
}: {
  searching: boolean;
  onCreate: () => void;
  onAddExamples: () => void;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-xl border border-dashed px-6 py-16 text-center">
      <div className="grid size-12 place-items-center rounded-xl bg-muted text-muted-foreground">
        {searching ? <Search className="size-5" /> : <FilePlus2 className="size-5" />}
      </div>
      <h2 className="mt-4 text-sm font-semibold">
        {searching ? 'No specs match your search' : 'No specs yet'}
      </h2>
      <p className="mt-1 max-w-sm text-sm text-muted-foreground">
        {searching
          ? 'Try another name.'
          : 'A spec maps paths of one JSON document to another. Create one, or start from the examples: each opens in the Debugger with an input to run it on.'}
      </p>
      {!searching && (
        <div className="mt-5 flex gap-2">
          <Button size="sm" variant="outline" onClick={onAddExamples}>
            <Sparkles />
            Add examples
          </Button>
          <Button size="sm" onClick={onCreate}>
            <Plus />
            New spec
          </Button>
        </div>
      )}
    </div>
  );
}
