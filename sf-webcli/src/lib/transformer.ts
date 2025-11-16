/**
 * Apply a transformation spec to input data
 * This is a simple implementation that supports basic transformations
 */
export function transformData(inputData: any, spec: any): any {
    try {
        // If spec has a transform function as a string, evaluate it
        if (spec.type === 'function' && spec.transform) {
            const fn = new Function('data', spec.transform);
            return fn(inputData);
        }

        // If spec has mappings, apply field mappings
        if (spec.type === 'mapping' && spec.mappings) {
            return applyMappings(inputData, spec.mappings);
        }

        // If spec has rules, apply transformation rules
        if (spec.type === 'rules' && spec.rules) {
            return applyRules(inputData, spec.rules);
        }

        // Default: return input as-is
        return inputData;
    } catch (error) {
        throw new Error(`Transformation error: ${error instanceof Error ? error.message : 'Unknown error'}`);
    }
}

function applyMappings(data: any, mappings: Record<string, string>): any {
    const result: any = {};

    for (const [targetKey, sourcePath] of Object.entries(mappings)) {
        const value = getValueByPath(data, sourcePath);
        setValueByPath(result, targetKey, value);
    }

    return result;
}

function applyRules(data: any, rules: any[]): any {
    let result = JSON.parse(JSON.stringify(data)); // Deep clone

    for (const rule of rules) {
        if (rule.type === 'rename') {
            result = renameField(result, rule.from, rule.to);
        } else if (rule.type === 'delete') {
            result = deleteField(result, rule.field);
        } else if (rule.type === 'add') {
            setValueByPath(result, rule.field, rule.value);
        }
    }

    return result;
}

function getValueByPath(obj: any, path: string): any {
    const keys = path.split('.');
    let current = obj;

    for (const key of keys) {
        if (current === null || current === undefined) return undefined;
        current = current[key];
    }

    return current;
}

function setValueByPath(obj: any, path: string, value: any): void {
    const keys = path.split('.');
    let current = obj;

    for (let i = 0; i < keys.length - 1; i++) {
        const key = keys[i];
        if (!(key in current) || typeof current[key] !== 'object') {
            current[key] = {};
        }
        current = current[key];
    }

    current[keys[keys.length - 1]] = value;
}

function renameField(obj: any, from: string, to: string): any {
    const value = getValueByPath(obj, from);
    const result = JSON.parse(JSON.stringify(obj));
    deleteField(result, from);
    setValueByPath(result, to, value);
    return result;
}

function deleteField(obj: any, path: string): any {
    const keys = path.split('.');
    const result = JSON.parse(JSON.stringify(obj));
    let current = result;

    for (let i = 0; i < keys.length - 1; i++) {
        if (!(keys[i] in current)) return result;
        current = current[keys[i]];
    }

    delete current[keys[keys.length - 1]];
    return result;
}
