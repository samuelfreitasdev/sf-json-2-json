import {Card, CardContent, CardDescription, CardHeader, CardTitle} from '../ui/card';
import {Alert, AlertDescription} from '../ui/alert';
import {Tabs, TabsContent, TabsList, TabsTrigger} from '../ui/tabs';
import {BookOpen, Code, TestTube, Zap} from 'lucide-react';

export function WikiPage() {
    return (
        <div className="p-6 max-w-5xl mx-auto">
            <div className="mb-8">
                <div className="flex items-center gap-3 mb-2">
                    <BookOpen className="w-8 h-8"/>
                    <h1>Documentation</h1>
                </div>
                <p className="text-muted-foreground">
                    Learn how to create and use JSON transformation specs
                </p>
            </div>

            <Tabs defaultValue="overview" className="space-y-6">
                <TabsList>
                    <TabsTrigger value="overview">Overview</TabsTrigger>
                    <TabsTrigger value="mapping">Field Mapping</TabsTrigger>
                    <TabsTrigger value="rules">Rules</TabsTrigger>
                    <TabsTrigger value="function">Functions</TabsTrigger>
                </TabsList>

                <TabsContent value="overview" className="space-y-6">
                    <Card>
                        <CardHeader>
                            <CardTitle>What are JSON Specs?</CardTitle>
                            <CardDescription>Understanding transformation specifications</CardDescription>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <p>
                                JSON Specs are configuration files that define how to transform one JSON structure into
                                another.
                                This tool supports three types of transformations:
                            </p>
                            <ul className="list-disc pl-6 space-y-2">
                                <li><strong>Field Mapping:</strong> Map fields from source to target using dot notation
                                </li>
                                <li><strong>Rules:</strong> Apply a sequence of transformation rules (rename, delete,
                                    add)
                                </li>
                                <li><strong>Functions:</strong> Use custom JavaScript functions for complex
                                    transformations
                                </li>
                            </ul>
                        </CardContent>
                    </Card>

                    <Card>
                        <CardHeader>
                            <CardTitle>Getting Started</CardTitle>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <div className="flex gap-3">
                                    <Code className="w-5 h-5 mt-1 text-primary"/>
                                    <div>
                                        <h4>1. Create a Spec</h4>
                                        <p className="text-muted-foreground">
                                            Go to the Editor page and create a new transformation spec
                                        </p>
                                    </div>
                                </div>
                                <div className="flex gap-3">
                                    <Zap className="w-5 h-5 mt-1 text-primary"/>
                                    <div>
                                        <h4>2. Define Transform</h4>
                                        <p className="text-muted-foreground">
                                            Write your JSON configuration using one of the supported types
                                        </p>
                                    </div>
                                </div>
                                <div className="flex gap-3">
                                    <TestTube className="w-5 h-5 mt-1 text-primary"/>
                                    <div>
                                        <h4>3. Test It</h4>
                                        <p className="text-muted-foreground">
                                            Use the Tester page to verify your transformation works correctly
                                        </p>
                                    </div>
                                </div>
                                <div className="flex gap-3">
                                    <BookOpen className="w-5 h-5 mt-1 text-primary"/>
                                    <div>
                                        <h4>4. Manage Specs</h4>
                                        <p className="text-muted-foreground">
                                            View, edit, duplicate, or delete specs from the Specs List
                                        </p>
                                    </div>
                                </div>
                            </div>
                        </CardContent>
                    </Card>
                </TabsContent>

                <TabsContent value="mapping" className="space-y-6">
                    <Card>
                        <CardHeader>
                            <CardTitle>Field Mapping</CardTitle>
                            <CardDescription>Map fields from source to target structure</CardDescription>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <p>
                                Field mapping allows you to specify how fields in the input JSON should be mapped to
                                fields in the output JSON.
                                Use dot notation to access nested properties.
                            </p>

                            <div>
                                <h4 className="mb-2">Configuration Format</h4>
                                <pre className="bg-muted p-4 rounded-lg overflow-auto">
                  <code>{`{
  "type": "mapping",
  "mappings": {
    "target.field.path": "source.field.path"
  }
}`}</code>
                </pre>
                            </div>

                            <Alert>
                                <AlertDescription>
                                    The key is the target path where the value should be placed, and the value is the
                                    source path to read from.
                                </AlertDescription>
                            </Alert>

                            <div>
                                <h4 className="mb-2">Example</h4>
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                    <div>
                                        <p className="mb-2">Input:</p>
                                        <pre className="bg-muted p-4 rounded-lg overflow-auto">
                      <code>{`{
  "fullName": "John Doe",
  "emailAddress": "john@example.com"
}`}</code>
                    </pre>
                                    </div>
                                    <div>
                                        <p className="mb-2">Output:</p>
                                        <pre className="bg-muted p-4 rounded-lg overflow-auto">
                      <code>{`{
  "user": {
    "name": "John Doe",
    "email": "john@example.com"
  }
}`}</code>
                    </pre>
                                    </div>
                                </div>
                                <p className="mt-2">Spec configuration:</p>
                                <pre className="bg-muted p-4 rounded-lg overflow-auto">
                  <code>{`{
  "type": "mapping",
  "mappings": {
    "user.name": "fullName",
    "user.email": "emailAddress"
  }
}`}</code>
                </pre>
                            </div>
                        </CardContent>
                    </Card>
                </TabsContent>

                <TabsContent value="rules" className="space-y-6">
                    <Card>
                        <CardHeader>
                            <CardTitle>Transformation Rules</CardTitle>
                            <CardDescription>Apply sequential transformations to your data</CardDescription>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <p>
                                Rules allow you to apply a sequence of transformations. Each rule is processed in order.
                            </p>

                            <div>
                                <h4 className="mb-2">Configuration Format</h4>
                                <pre className="bg-muted p-4 rounded-lg overflow-auto">
                  <code>{`{
  "type": "rules",
  "rules": [
    { "type": "rename", "from": "oldName", "to": "newName" },
    { "type": "delete", "field": "unwanted" },
    { "type": "add", "field": "newField", "value": "value" }
  ]
}`}</code>
                </pre>
                            </div>

                            <div className="space-y-4">
                                <div>
                                    <h4>Available Rule Types</h4>
                                    <ul className="list-disc pl-6 space-y-2 mt-2">
                                        <li>
                                            <strong>rename:</strong> Rename a field
                                            <pre className="bg-muted p-2 rounded mt-1 text-sm">
                        <code>{`{ "type": "rename", "from": "oldField", "to": "newField" }`}</code>
                      </pre>
                                        </li>
                                        <li>
                                            <strong>delete:</strong> Remove a field
                                            <pre className="bg-muted p-2 rounded mt-1 text-sm">
                        <code>{`{ "type": "delete", "field": "unwantedField" }`}</code>
                      </pre>
                                        </li>
                                        <li>
                                            <strong>add:</strong> Add a new field with a value
                                            <pre className="bg-muted p-2 rounded mt-1 text-sm">
                        <code>{`{ "type": "add", "field": "newField", "value": "defaultValue" }`}</code>
                      </pre>
                                        </li>
                                    </ul>
                                </div>
                            </div>
                        </CardContent>
                    </Card>
                </TabsContent>

                <TabsContent value="function" className="space-y-6">
                    <Card>
                        <CardHeader>
                            <CardTitle>Custom Functions</CardTitle>
                            <CardDescription>Use JavaScript for complex transformations</CardDescription>
                        </CardHeader>
                        <CardContent className="space-y-4">
                            <p>
                                For complex transformations, you can write custom JavaScript functions. The function
                                receives
                                the input data as a parameter named <code
                                className="bg-muted px-1 rounded">data</code> and should return the transformed result.
                            </p>

                            <Alert>
                                <AlertDescription>
                                    The function body should be a return statement. You have access to standard
                                    JavaScript methods.
                                </AlertDescription>
                            </Alert>

                            <div>
                                <h4 className="mb-2">Configuration Format</h4>
                                <pre className="bg-muted p-4 rounded-lg overflow-auto">
                  <code>{`{
  "type": "function",
  "transform": "return { ...data, processed: true };"
}`}</code>
                </pre>
                            </div>

                            <div>
                                <h4 className="mb-2">Examples</h4>

                                <div className="space-y-4">
                                    <div>
                                        <p className="mb-2">Add timestamp:</p>
                                        <pre className="bg-muted p-4 rounded-lg overflow-auto">
                      <code>{`{
  "type": "function",
  "transform": "return { ...data, timestamp: Date.now() };"
}`}</code>
                    </pre>
                                    </div>

                                    <div>
                                        <p className="mb-2">Transform array:</p>
                                        <pre className="bg-muted p-4 rounded-lg overflow-auto">
                      <code>{`{
  "type": "function",
  "transform": "return { users: data.map(u => ({ name: u.fullName, email: u.email })) };"
}`}</code>
                    </pre>
                                    </div>

                                    <div>
                                        <p className="mb-2">Conditional logic:</p>
                                        <pre className="bg-muted p-4 rounded-lg overflow-auto">
                      <code>{`{
  "type": "function",
  "transform": "return { ...data, status: data.age >= 18 ? 'adult' : 'minor' };"
}`}</code>
                    </pre>
                                    </div>
                                </div>
                            </div>
                        </CardContent>
                    </Card>
                </TabsContent>
            </Tabs>
        </div>
    );
}
