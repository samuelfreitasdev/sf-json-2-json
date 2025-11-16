import {Spec} from './types';

const STORAGE_KEY = 'json-specs';

export const specsStorage = {
    getAll: (): Spec[] => {
        try {
            const data = localStorage.getItem(STORAGE_KEY);
            return data ? JSON.parse(data) : [];
        } catch (error) {
            console.error('Error reading specs from storage:', error);
            return [];
        }
    },

    save: (specs: Spec[]): void => {
        try {
            localStorage.setItem(STORAGE_KEY, JSON.stringify(specs));
        } catch (error) {
            console.error('Error saving specs to storage:', error);
        }
    },

    create: (spec: Omit<Spec, 'id' | 'createdAt' | 'updatedAt'>): Spec => {
        const specs = specsStorage.getAll();
        const newSpec: Spec = {
            schemaVersion: '1.0',
            published: false,
            targetTopic: '',
            ...spec,
            id: crypto.randomUUID(),
            createdAt: new Date().toISOString(),
            updatedAt: new Date().toISOString(),
        };
        specs.push(newSpec);
        specsStorage.save(specs);
        return newSpec;
    },

    update: (id: string, updates: Partial<Spec>): Spec | null => {
        const specs = specsStorage.getAll();
        const index = specs.findIndex(s => s.id === id);
        if (index === -1) return null;

        specs[index] = {
            ...specs[index],
            ...updates,
            id: specs[index].id,
            createdAt: specs[index].createdAt,
            updatedAt: new Date().toISOString(),
        };
        specsStorage.save(specs);
        return specs[index];
    },

    delete: (id: string): boolean => {
        const specs = specsStorage.getAll();
        const filtered = specs.filter(s => s.id !== id);
        if (filtered.length === specs.length) return false;
        specsStorage.save(filtered);
        return true;
    },

    getById: (id: string): Spec | null => {
        const specs = specsStorage.getAll();
        return specs.find(s => s.id === id) || null;
    },
};
