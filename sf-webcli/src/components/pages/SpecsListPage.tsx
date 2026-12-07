import { useState, useEffect } from "react";
import { Spec } from "../../lib/types";
import { api } from "../../lib/api";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "../ui/card";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "../ui/alert-dialog";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "../ui/dialog";
import { Label } from "../ui/label";
import { Textarea } from "../ui/textarea";
import { Plus, Trash2, Edit, Copy, Bug } from "lucide-react";
import { toast } from "sonner@2.0.3";

interface SpecsListPageProps {
  onEditSpec: (name: string) => void;
  onDebugSpec: (name: string) => void;
}

const fail = (error: unknown) =>
  toast.error(error instanceof Error ? error.message : String(error));

export function SpecsListPage({
  onEditSpec,
  onDebugSpec,
}: SpecsListPageProps) {
  const [specs, setSpecs] = useState<Spec[]>([]);
  const [deleteDialogOpen, setDeleteDialogOpen] =
    useState(false);
  const [createDialogOpen, setCreateDialogOpen] =
    useState(false);
  const [specToDelete, setSpecToDelete] = useState<
    string | null
  >(null);
  const [searchQuery, setSearchQuery] = useState("");

  const [newSpecName, setNewSpecName] = useState("");
  const [newSpecDescription, setNewSpecDescription] =
    useState("");

  // The API searches names, ignoring case.
  useEffect(() => {
    loadSpecs();
  }, [searchQuery]);

  const loadSpecs = () =>
    api
      .list(searchQuery)
      .then((page) => setSpecs(page.content))
      .catch(fail);

  const handleDelete = (name: string) => {
    setSpecToDelete(name);
    setDeleteDialogOpen(true);
  };

  const confirmDelete = async () => {
    if (specToDelete) {
      try {
        await api.remove(specToDelete);
        toast.success("Spec deleted");
        await loadSpecs();
      } catch (error) {
        fail(error);
      }
    }
    setDeleteDialogOpen(false);
    setSpecToDelete(null);
  };

  const handleCreate = async () => {
    if (!newSpecName.trim()) {
      toast.error("Please enter a spec name");
      return;
    }
    try {
      await api.create({
        name: newSpecName.trim(),
        description: newSpecDescription,
        specification: { pathMappings: [] },
      });
      toast.success("Spec created");
      setCreateDialogOpen(false);
      onEditSpec(newSpecName.trim());
    } catch (error) {
      fail(error);
    }
    setNewSpecName("");
    setNewSpecDescription("");
  };

  const handleDuplicate = async (spec: Spec) => {
    try {
      await api.create({
        name: `${spec.name}-copy`,
        description: spec.description,
        specification: spec.specification,
      });
      toast.success("Spec duplicated");
      await loadSpecs();
    } catch (error) {
      fail(error);
    }
  };

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <div className="mb-6 flex items-center justify-between gap-4">
        <div className="flex-1">
          <Input
            placeholder="Search specs..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="max-w-md"
          />
        </div>
        <Button onClick={() => setCreateDialogOpen(true)}>
          <Plus className="w-4 h-4 mr-2" />
          New Spec
        </Button>
      </div>

      {specs.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center">
            <p className="text-muted-foreground mb-4">
              {searchQuery
                ? "No specs found matching your search"
                : "No specs yet. Create your first spec to get started."}
            </p>
            {!searchQuery && (
              <Button onClick={() => setCreateDialogOpen(true)}>
                <Plus className="w-4 h-4 mr-2" />
                Create First Spec
              </Button>
            )}
          </CardContent>
        </Card>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {specs.map((spec) => (
            <Card
              key={spec.name}
              className="hover:shadow-lg transition-shadow"
            >
              <CardHeader>
                <CardTitle>{spec.name}</CardTitle>
                <CardDescription>
                  {spec.description || "No description"}
                </CardDescription>
              </CardHeader>
              <CardContent>
                <div className="space-y-2">
                  <p className="text-muted-foreground">
                    Version:{" "}
                    <span className="text-foreground">
                      v{spec.version}
                    </span>
                  </p>
                  <p className="text-muted-foreground">
                    Mappings:{" "}
                    <span className="text-foreground">
                      {spec.specification.pathMappings.length}
                    </span>
                    {" · "}Lookup tables:{" "}
                    <span className="text-foreground">
                      {spec.specification.lookupTables?.length ?? 0}
                    </span>
                  </p>
                  {spec.createdAt && (
                    <p className="text-muted-foreground">
                      Saved:{" "}
                      {new Date(spec.createdAt).toLocaleString()}
                    </p>
                  )}
                  <div className="flex gap-2 mt-4">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => onEditSpec(spec.name)}
                      className="flex-1"
                    >
                      <Edit className="w-4 h-4 mr-2" />
                      Edit
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      title="Debug"
                      onClick={() => onDebugSpec(spec.name)}
                    >
                      <Bug className="w-4 h-4" />
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      title="Duplicate"
                      onClick={() => handleDuplicate(spec)}
                    >
                      <Copy className="w-4 h-4" />
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleDelete(spec.name)}
                    >
                      <Trash2 className="w-4 h-4 text-destructive" />
                    </Button>
                  </div>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      {/* Create Dialog */}
      <Dialog
        open={createDialogOpen}
        onOpenChange={setCreateDialogOpen}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Create New Spec</DialogTitle>
            <DialogDescription>
              Create a new JSON transformation spec
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-4">
            <div>
              <Label htmlFor="name">Name</Label>
              <Input
                id="name"
                value={newSpecName}
                onChange={(e) => setNewSpecName(e.target.value)}
                placeholder="My Transformation Spec"
              />
            </div>
            <div>
              <Label htmlFor="description">Description</Label>
              <Textarea
                id="description"
                value={newSpecDescription}
                onChange={(e) =>
                  setNewSpecDescription(e.target.value)
                }
                placeholder="Describe what this spec does..."
                rows={3}
              />
            </div>
          </div>
          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setCreateDialogOpen(false)}
            >
              Cancel
            </Button>
            <Button onClick={handleCreate}>Create</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Delete Dialog */}
      <AlertDialog
        open={deleteDialogOpen}
        onOpenChange={setDeleteDialogOpen}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Are you sure?</AlertDialogTitle>
            <AlertDialogDescription>
              This action cannot be undone. This will
              permanently delete the spec and all of its versions.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Cancel</AlertDialogCancel>
            <AlertDialogAction onClick={confirmDelete}>
              Delete
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}