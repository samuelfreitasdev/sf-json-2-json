import {useEffect, useState} from 'react';
import {Spec} from '../../lib/types';
import {specsStorage} from '../../lib/storage';
import {transformData} from '../../lib/transformer';
import {Button} from '../ui/button';
import {Label} from '../ui/label';
import {Textarea} from '../ui/textarea';
import {Card, CardContent, CardDescription, CardHeader, CardTitle} from '../ui/card';
import {Select, SelectContent, SelectItem, SelectTrigger, SelectValue} from '../ui/select';
import {Alert, AlertDescription} from '../ui/alert';
import {AlertCircle, CheckCircle, Copy, Play} from 'lucide-react';
import {toast} from 'sonner@2.0.3';

export function SpecTesterPage() {
    const [specs, setSpecs] = useState<Spec[]>([]);
    const [selectedSpecId, setSelectedSpecId] = useState('');
    const [inputJson, setInputJson] = useState('');
    const [outputJson, setOutputJson] = useState('');
    const [inputError, setInputError] = useState<string | null>(null);
    const [transformError, setTransformError] = useState<string | null>(null);
    const [hasRun, setHasRun] = useState(false);

    useEffect(() => {
        setSpecs(specsStorage.getAll());
    }, []);

    const handleInputChange = (value: string) => {
        setInputJson(value);

        try {
            if (value.trim()) {
                JSON.parse(value);
                setInputError(null);
            }
        } catch (error) {
            setInputError(error instanceof Error ? error.message : 'Invalid JSON');
        }
    };

    const handleTransform = () => {
        if (!selectedSpecId) {
            toast.error('Please select a spec');
            return;
        }

        let inputData;
        try {
            inputData = JSON.parse(inputJson);
        } catch (error) {
            toast.error('Invalid input JSON');
            return;
        }

        const spec = specsStorage.getById(selectedSpecId);
        if (!spec) {
            toast.error('Spec not found');
            return;
        }

        try {
            const result = transformData(inputData, spec.config);
            setOutputJson(JSON.stringify(result, null, 2));
            setTransformError(null);
            setHasRun(true);
            toast.success('Transformation completed successfully');
        } catch (error) {
            setTransformError(error instanceof Error ? error.message : 'Transformation failed');
            setOutputJson('');
            setHasRun(true);
        }
    };

    const loadExample = () => {
        const exampleInput = {
            fullName: 'John Doe',
            emailAddress: 'john@example.com',
            age: 30,
            oldField: 'value',
            unwantedField: 'remove this'
        };
        setInputJson(JSON.stringify(exampleInput, null, 2));
        setInputError(null);
    };

    const copyOutput = () => {
        navigator.clipboard.writeText(outputJson);
        toast.success('Output copied to clipboard');
    };

    return (
        <div className="p-6 max-w-7xl mx-auto">
            <div className="mb-6">
                <Label htmlFor="spec-select">Select Spec</Label>
                <div className="flex gap-2">
                    <Select value={selectedSpecId} onValueChange={setSelectedSpecId}>
                        <SelectTrigger id="spec-select" className="flex-1">
                            <SelectValue placeholder="Select a spec to test"/>
                        </SelectTrigger>
                        <SelectContent>
                            {specs.map((spec) => (
                                <SelectItem key={spec.id} value={spec.id}>
                                    {spec.name}
                                </SelectItem>
                            ))}
                        </SelectContent>
                    </Select>
                    <Button onClick={handleTransform} disabled={!selectedSpecId || !!inputError}>
                        <Play className="w-4 h-4 mr-2"/>
                        Transform
                    </Button>
                </div>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <Card>
                    <CardHeader>
                        <div className="flex items-center justify-between">
                            <div>
                                <CardTitle>Input Data</CardTitle>
                                <CardDescription>Enter JSON data to transform</CardDescription>
                            </div>
                            <Button variant="outline" size="sm" onClick={loadExample}>
                                Load Example
                            </Button>
                        </div>
                    </CardHeader>
                    <CardContent>
                        <Textarea
                            value={inputJson}
                            onChange={(e) => handleInputChange(e.target.value)}
                            placeholder='{"key": "value"}'
                            rows={20}
                            className="font-mono"
                        />
                        {inputError && (
                            <Alert variant="destructive" className="mt-4">
                                <AlertCircle className="h-4 w-4"/>
                                <AlertDescription>{inputError}</AlertDescription>
                            </Alert>
                        )}
                    </CardContent>
                </Card>

                <Card>
                    <CardHeader>
                        <div className="flex items-center justify-between">
                            <div>
                                <CardTitle>Output Data</CardTitle>
                                <CardDescription>Transformation result</CardDescription>
                            </div>
                            {outputJson && (
                                <Button variant="outline" size="sm" onClick={copyOutput}>
                                    <Copy className="w-4 h-4 mr-2"/>
                                    Copy
                                </Button>
                            )}
                        </div>
                    </CardHeader>
                    <CardContent>
                        {!hasRun ? (
                            <div className="flex items-center justify-center h-[500px] text-muted-foreground">
                                Run transformation to see results
                            </div>
                        ) : transformError ? (
                            <div className="space-y-4">
                                <Alert variant="destructive">
                                    <AlertCircle className="h-4 w-4"/>
                                    <AlertDescription>{transformError}</AlertDescription>
                                </Alert>
                            </div>
                        ) : (
                            <div className="space-y-4">
                                <Alert>
                                    <CheckCircle className="h-4 w-4"/>
                                    <AlertDescription>Transformation successful</AlertDescription>
                                </Alert>
                                <Textarea
                                    value={outputJson}
                                    readOnly
                                    rows={18}
                                    className="font-mono"
                                />
                            </div>
                        )}
                    </CardContent>
                </Card>
            </div>

            {selectedSpecId && (
                <Card className="mt-6">
                    <CardHeader>
                        <CardTitle>Current Spec Configuration</CardTitle>
                    </CardHeader>
                    <CardContent>
            <pre className="bg-muted p-4 rounded-lg overflow-auto">
              <code>{JSON.stringify(specsStorage.getById(selectedSpecId)?.config, null, 2)}</code>
            </pre>
                    </CardContent>
                </Card>
            )}
        </div>
    );
}
