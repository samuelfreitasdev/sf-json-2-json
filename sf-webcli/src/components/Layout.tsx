import {ReactNode, useState} from 'react';
import {BookOpen, FileEdit, FileJson, Menu, TestTube} from 'lucide-react';
import {PageType} from '../lib/types';
import {Button} from './ui/button';

interface LayoutProps {
    children: ReactNode;
    currentPage: PageType;
    onNavigate: (page: PageType) => void;
}

export function Layout({children, currentPage, onNavigate}: LayoutProps) {
    const [sidebarOpen, setSidebarOpen] = useState(true);

    const navItems = [
        {id: 'list' as PageType, label: 'Specs List', icon: FileJson},
        {id: 'editor' as PageType, label: 'Editor', icon: FileEdit},
        {id: 'tester' as PageType, label: 'Tester', icon: TestTube},
        {id: 'wiki' as PageType, label: 'Documentation', icon: BookOpen},
    ];

    return (
        <div className="flex h-screen bg-background">
            {/* Sidebar */}
            <aside
                className={`${
                    sidebarOpen ? 'w-64' : 'w-0'
                } transition-all duration-300 bg-card border-r border-border flex flex-col overflow-hidden`}
            >
                <div className="h-16 px-6 border-b border-border flex items-center">
                    <h1 className="flex items-center gap-2">
                        <FileJson className="w-6 h-6"/>
                        JSON Spec Manager
                    </h1>
                </div>

                <nav className="flex-1 p-4">
                    <ul className="space-y-2">
                        {navItems.map((item) => {
                            const Icon = item.icon;
                            return (
                                <li key={item.id}>
                                    <button
                                        onClick={() => onNavigate(item.id)}
                                        className={`w-full flex items-center gap-3 px-4 py-3 rounded-lg transition-colors ${
                                            currentPage === item.id
                                                ? 'bg-primary text-primary-foreground'
                                                : 'hover:bg-accent'
                                        }`}
                                    >
                                        <Icon className="w-5 h-5"/>
                                        <span>{item.label}</span>
                                    </button>
                                </li>
                            );
                        })}
                    </ul>
                </nav>

                <div className="p-4 border-t border-border">
                    <p className="text-muted-foreground px-4">
                        Manage and test JSON transformation specs
                    </p>
                </div>
            </aside>

            {/* Main content */}
            <div className="flex-1 flex flex-col overflow-hidden">
                <header className="h-16 border-b border-border flex items-center px-6 bg-card">
                    <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => setSidebarOpen(!sidebarOpen)}
                        className="mr-4"
                    >
                        <Menu className="w-5 h-5"/>
                    </Button>
                    <h2>
                        {navItems.find((item) => item.id === currentPage)?.label}
                    </h2>
                </header>

                <main className="flex-1 overflow-auto">
                    {children}
                </main>
            </div>
        </div>
    );
}
