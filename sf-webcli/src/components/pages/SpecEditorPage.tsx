import {useEffect, useState} from 'react';
import {Spec} from '../../lib/types';
import {specsStorage} from '../../lib/storage';
import {Button} from '../ui/button';
import {Input} from '../ui/input';
import {Label} from '../ui/label';
import {Textarea} from '../ui/textarea';
import {Card, CardContent, CardDescription, CardHeader, CardTitle} from '../ui/card';
import {Select, SelectContent, SelectItem, SelectTrigger, SelectValue} from '../ui/select';
import {Switch} from '../ui/switch';
import {AlertCircle, Save} from 'lucide-react';
import {toast} from 'sonner@2.0.3';
import {Alert, AlertDescription} from '../ui/alert';

interface SpecEditorPageProps {
    specId?: string;
    onSaved?: () => void;
}

export function SpecEditorPage({specId, onSaved}: SpecEditorPageProps) {
    const [name, setName] = useState('');
    const [description, setDescription] = useState('');
    const [schemaVersion, setSchemaVersion] = useState('1.0');
    const [published, setPublished] = useState(false);
    const [targetTopic, setTargetTopic] = useState('');
    const [configJson, setConfigJson] = useState('');
    const [jsonError, setJsonError] = useState<string | null>(null);
    const [selectedSpec, setSelectedSpec] = useState<string>(specId || '');
    const [specs, setSpecs] = useState<Spec[]>([]);

    useEffect(() => {
        setSpecs(specsStorage.getAll());
    }, []);

    useEffect(() => {
        if (specId) {
            setSelectedSpec(specId);
            loadSpec(specId);
        }
    }, [specId]);

    const loadSpec = (id: string) => {
        const spec = specsStorage.getById(id);
        if (spec) {
            setName(spec.name);
            setDescription(spec.description);
            setSchemaVersion(spec.schemaVersion || '1.0');
            setPublished(spec.published || false);
            setTargetTopic(spec.targetTopic || '');
            setConfigJson(JSON.stringify(spec.config, null, 2));
            setJsonError(null);
        }
    };

    const handleConfigChange = (value: string) => {
        setConfigJson(value);

        // Validate JSON
        try {
            if (value.trim()) {
                JSON.parse(value);
                setJsonError(null);
            }
        } catch (error) {
            setJsonError(error instanceof Error ? error.message : 'Invalid JSON');
        }
    };

    const handleSave = () => {
        if (!name.trim()) {
            toast.error('Please enter a spec name');
            return;
        }

        let config;
        try {
            config = JSON.parse(configJson);
        } catch (error) {
            toast.error('Invalid JSON configuration');
            return;
        }

        if (selectedSpec) {
            specsStorage.update(selectedSpec, {
                name,
                description,
                schemaVersion,
                published,
                targetTopic,
                config,
            });
            toast.success('Spec updated successfully');
        } else {
            const newSpec = specsStorage.create({
                name,
                description,
                schemaVersion,
                published,
                targetTopic,
                config,
            });
            setSelectedSpec(newSpec.id);
            setSpecs(specsStorage.getAll());
            toast.success('Spec created successfully');
        }

        if (onSaved) {
            onSaved();
        }
    };

    const handleSpecSelect = (value: string) => {
        if (value === '__new__') {
            setSelectedSpec('');
            setName('');
            setDescription('');
            setSchemaVersion('1.0');
            setPublished(false);
            setTargetTopic('');
            setConfigJson('');
            setJsonError(null);
        } else {
            setSelectedSpec(value);
            loadSpec(value);
        }
    };

    const exampleConfigs = {
        mapping: {
            type: 'mapping',
            mappings: {
                'user.name': 'fullName',
                'user.email': 'emailAddress',
                'user.age': 'age'
            }
        },
        rules: {
            type: 'rules',
            rules: [
                {type: 'rename', from: 'oldField', to: 'newField'},
                {type: 'delete', field: 'unwantedField'},
                {type: 'add', field: 'newField', value: 'defaultValue'}
            ]
        },
        function: {
            type: 'function',
            transform: 'return { ...data, processed: true, timestamp: Date.now() };'
        }
    };

    const loadExample = (type: keyof typeof exampleConfigs) => {
        setConfigJson(JSON.stringify(exampleConfigs[type], null, 2));
        setJsonError(null);
    };

    return (
        <div className="p-6 max-w-5xl mx-auto">
            <div className="mb-6">
                <Label htmlFor="spec-select">Select Spec to Edit</Label>
                <Select value={selectedSpec || '__new__'} onValueChange={handleSpecSelect}>
                    <SelectTrigger id="spec-select">
                        <SelectValue placeholder="Create new or select existing spec"/>
                    </SelectTrigger>
                    <SelectContent>
                        <SelectItem value="__new__">Create New Spec</SelectItem>
                        {specs.map((spec) => (
                            <SelectItem key={spec.id} value={spec.id}>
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
                            <CardDescription>Basic information about the spec</CardDescription>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <div>
                                <Label htmlFor="name">Name</Label>
                                <Input
                                    id="name"
                                    value={name}
                                    onChange={(e) => setName(e.target.value)}
                                    placeholder="My Transformation Spec"
                                />
                            </div>
                            <div>
                                <Label htmlFor="description">Description</Label>
                                <Textarea
                                    id="description"
                                    value={description}
                                    onChange={(e) => setDescription(e.target.value)}
                                    placeholder="Describe what this spec does..."
                                    rows={3}
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-4">
                                <div>
                                    <Label htmlFor="schemaVersion">Schema Version</Label>
                                    <Input
                                        id="schemaVersion"
                                        value={schemaVersion}
                                        onChange={(e) => setSchemaVersion(e.target.value)}
                                        placeholder="1.0"
                                    />
                                </div>
                                <div>
                                    <Label htmlFor="targetTopic">Target Topic</Label>
                                    <Input
                                        id="targetTopic"
                                        value={targetTopic}
                                        onChange={(e) => setTargetTopic(e.target.value)}
                                        placeholder="events/topic"
                                    />
                                </div>
                            </div>
                            <div className="flex items-center justify-between">
                                <Label htmlFor="published">Published</Label>
                                <Switch
                                    id="published"
                                    checked={published}
                                    onCheckedChange={setPublished}
                                />
                            </div>
                        </CardContent>
                    </Card>

                    <Card>
                        <CardHeader>
                            <CardTitle>Examples</CardTitle>
                            <CardDescription>Load example configurations</CardDescription>
                        </CardHeader>
                        <CardContent className="space-y-2">
                            <Button
                                variant="outline"
                                className="w-full justify-start"
                                onClick={() => loadExample('mapping')}
                            >
                                Field Mapping
                            </Button>
                            <Button
                                variant="outline"
                                className="w-full justify-start"
                                onClick={() => loadExample('rules')}
                            >
                                Transformation Rules
                            </Button>
                            <Button
                                variant="outline"
                                className="w-full justify-start"
                                onClick={() => loadExample('function')}
                            >
                                Custom Function
                            </Button>
                        </CardContent>
                    </Card>
                </div>

                <div className="space-y-6">
                    <Card>
                        <CardHeader>
                            <CardTitle>JSON Configuration</CardTitle>
                            <CardDescription>Define the transformation logic</CardDescription>
                        </CardHeader>
                        <CardContent>
                            <Textarea
                                value={configJson}
                                onChange={(e) => handleConfigChange(e.target.value)}
                                placeholder="Enter JSON configuration..."
                                rows={20}
                                className="font-mono"
                            />
                            {jsonError && (
                                <Alert variant="destructive" className="mt-4">
                                    <AlertCircle className="h-4 w-4"/>
                                    <AlertDescription>{jsonError}</AlertDescription>
                                </Alert>
                            )}
                        </CardContent>
                    </Card>

                    <Button onClick={handleSave} className="w-full" disabled={!!jsonError}>
                        <Save className="w-4 h-4 mr-2"/>
                        {selectedSpec ? 'Update Spec' : 'Create Spec'}
                    </Button>
                </div>
            </div>
        </div>
    );
}
