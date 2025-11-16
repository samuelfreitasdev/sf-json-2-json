import {useEffect, useState} from "react";
import {Spec} from "../../lib/types";
import {specsStorage} from "../../lib/storage";
import {Button} from "../ui/button";
import {Input} from "../ui/input";
import {Card, CardContent, CardDescription, CardHeader, CardTitle,} from "../ui/card";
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
import {Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle,} from "../ui/dialog";
import {Label} from "../ui/label";
import {Textarea} from "../ui/textarea";
import {CheckCircle, Circle, Copy, Edit, Plus, Trash2,} from "lucide-react";
import {toast} from "sonner@2.0.3";

interface SpecsListPageProps {
    onEditSpec: (specId: string) => void;
}

export function SpecsListPage({
                                  onEditSpec,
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

    useEffect(() => {
        loadSpecs();
    }, []);

    const loadSpecs = () => {
        setSpecs(specsStorage.getAll());
    };

    const handleDelete = (id: string) => {
        setSpecToDelete(id);
        setDeleteDialogOpen(true);
    };

    const confirmDelete = () => {
        if (specToDelete) {
            specsStorage.delete(specToDelete);
            loadSpecs();
            toast.success("Spec deleted successfully");
        }
        setDeleteDialogOpen(false);
        setSpecToDelete(null);
    };

    const handleCreate = () => {
        if (!newSpecName.trim()) {
            toast.error("Please enter a spec name");
            return;
        }

        specsStorage.create({
            name: newSpecName,
            description: newSpecDescription,
            schemaVersion: "1.0",
            published: false,
            targetTopic: "",
            config: {
                type: "mapping",
                mappings: {},
            },
        });

        loadSpecs();
        setCreateDialogOpen(false);
        setNewSpecName("");
        setNewSpecDescription("");
        toast.success("Spec created successfully");
    };

    const handleDuplicate = (spec: Spec) => {
        specsStorage.create({
            name: `${spec.name} (Copy)`,
            description: spec.description,
            schemaVersion: spec.schemaVersion,
            published: false,
            targetTopic: spec.targetTopic,
            config: JSON.parse(JSON.stringify(spec.config)),
        });
        loadSpecs();
        toast.success("Spec duplicated successfully");
    };

    const filteredSpecs = specs.filter(
        (spec) =>
            spec.name
                .toLowerCase()
                .includes(searchQuery.toLowerCase()) ||
            spec.description
                .toLowerCase()
                .includes(searchQuery.toLowerCase()),
    );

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
                    <Plus className="w-4 h-4 mr-2"/>
                    New Spec
                </Button>
            </div>

            {filteredSpecs.length === 0 ? (
                <Card>
                    <CardContent className="py-12 text-center">
                        <p className="text-muted-foreground mb-4">
                            {searchQuery
                                ? "No specs found matching your search"
                                : "No specs yet. Create your first spec to get started."}
                        </p>
                        {!searchQuery && (
                            <Button onClick={() => setCreateDialogOpen(true)}>
                                <Plus className="w-4 h-4 mr-2"/>
                                Create First Spec
                            </Button>
                        )}
                    </CardContent>
                </Card>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                    {filteredSpecs.map((spec) => (
                        <Card
                            key={spec.id}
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
                                    <div className="flex items-center gap-2">
                                        {spec.published ? (
                                            <CheckCircle className="w-4 h-4 text-primary"/>
                                        ) : (
                                            <Circle className="w-4 h-4 text-muted-foreground"/>
                                        )}
                                        <span className="text-muted-foreground">
                      {spec.published ? "Published" : "Draft"}
                    </span>
                                    </div>
                                    <p className="text-muted-foreground">
                                        Type:{" "}
                                        <span className="text-foreground">
                      {spec.config?.type || "Unknown"}
                    </span>
                                    </p>
                                    {spec.targetTopic && (
                                        <p className="text-muted-foreground">
                                            Topic:{" "}
                                            <span className="text-foreground">
                        {spec.targetTopic}
                      </span>
                                        </p>
                                    )}
                                    <p className="text-muted-foreground">
                                        Schema:{" "}
                                        <span className="text-foreground">
                      {spec.schemaVersion || "1.0"}
                    </span>
                                    </p>
                                    <p className="text-muted-foreground">
                                        Updated:{" "}
                                        {new Date(
                                            spec.updatedAt,
                                        ).toLocaleDateString()}
                                    </p>
                                    <div className="flex gap-2 mt-4">
                                        <Button
                                            variant="outline"
                                            size="sm"
                                            onClick={() => onEditSpec(spec.id)}
                                            className="flex-1"
                                        >
                                            <Edit className="w-4 h-4 mr-2"/>
                                            Edit
                                        </Button>
                                        <Button
                                            variant="outline"
                                            size="sm"
                                            onClick={() => handleDuplicate(spec)}
                                        >
                                            <Copy className="w-4 h-4"/>
                                        </Button>
                                        <Button
                                            variant="outline"
                                            size="sm"
                                            onClick={() => handleDelete(spec.id)}
                                        >
                                            <Trash2 className="w-4 h-4 text-destructive"/>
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
                            permanently delete the spec.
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