import { useState } from 'react';
import { Layout } from './components/Layout';
import { SpecsListPage } from './components/pages/SpecsListPage';
import { SpecEditorPage } from './components/pages/SpecEditorPage';
import { SpecTesterPage } from './components/pages/SpecTesterPage';
import { WikiPage } from './components/pages/WikiPage';
import { PageType } from './lib/types';
import { DebuggerExample } from './components/pages/debuggerExamples';
import { Toaster } from './components/ui/sonner';
import { ThemeProvider } from 'next-themes';

export default function App() {
  const [currentPage, setCurrentPage] = useState<PageType>('list');
  const [specName, setSpecName] = useState<string | undefined>();
  const [example, setExample] = useState<DebuggerExample | undefined>();

  const handleNavigate = (page: PageType) => {
    setCurrentPage(page);
    setSpecName(undefined);
    setExample(undefined);
  };

  const tryExample = (example: DebuggerExample) => {
    setSpecName(undefined);
    setExample(example);
    setCurrentPage('tester');
  };

  const open = (page: PageType) => (name: string) => {
    setSpecName(name);
    setCurrentPage(page);
  };

  return (
    <ThemeProvider
      attribute="class"
      defaultTheme="system"
      enableSystem
      disableTransitionOnChange
      // next-themes renders a script meant for server rendering, which never runs in this
      // client-only app: as a data block, React does not warn about it. index.html sets the
      // theme before the first paint instead.
      scriptProps={{ type: 'application/json' }}
    >
      <Layout currentPage={currentPage} onNavigate={handleNavigate}>
        {currentPage === 'list' && (
          <SpecsListPage onEditSpec={open('editor')} onDebugSpec={open('tester')} />
        )}
        {currentPage === 'editor' && (
          <SpecEditorPage specName={specName} onDebug={open('tester')} />
        )}
        {currentPage === 'tester' && <SpecTesterPage specName={specName} example={example} />}
        {currentPage === 'wiki' && <WikiPage onTryExample={tryExample} />}
      </Layout>
      <Toaster position="bottom-right" />
    </ThemeProvider>
  );
}
