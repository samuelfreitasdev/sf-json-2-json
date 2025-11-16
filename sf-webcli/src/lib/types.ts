export interface Spec {
    id: string;
    name: string;
    description: string;
    schemaVersion: string;
    published: boolean;
    targetTopic: string;
    config: any;
    createdAt: string;
    updatedAt: string;
}

export type PageType = 'list' | 'editor' | 'tester' | 'wiki';
