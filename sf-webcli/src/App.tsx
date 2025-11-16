import {useState} from 'react';
import {Layout} from './components/Layout';
import {SpecsListPage} from './components/pages/SpecsListPage';
import {SpecEditorPage} from './components/pages/SpecEditorPage';
import {SpecTesterPage} from './components/pages/SpecTesterPage';
import {WikiPage} from './components/pages/WikiPage';
import {PageType} from './lib/types';
import {Toaster} from './components/ui/sonner';

export default function App() {
    const [currentPage, setCurrentPage] = useState<PageType>('list');
    const [editingSpecId, setEditingSpecId] = useState<string | undefined>();

    const handleNavigate = (page: PageType) => {
        setCurrentPage(page);
        if (page !== 'editor') {
            setEditingSpecId(undefined);
        }
    };

    const handleEditSpec = (specId: string) => {
        setEditingSpecId(specId);
        setCurrentPage('editor');
    };

    const handleSpecSaved = () => {
        // Optionally navigate back to list after saving
        // setCurrentPage('list');
    };

    return (
        <>
            <Layout currentPage={currentPage} onNavigate={handleNavigate}>
                {currentPage === 'list' && <SpecsListPage onEditSpec={handleEditSpec}/>}
                {currentPage === 'editor' && (
                    <SpecEditorPage specId={editingSpecId} onSaved={handleSpecSaved}/>
                )}
                {currentPage === 'tester' && <SpecTesterPage/>}
                {currentPage === 'wiki' && <WikiPage/>}
            </Layout>
            <Toaster/>
        </>
    );
}
