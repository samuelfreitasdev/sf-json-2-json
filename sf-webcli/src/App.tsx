import { lazy, Suspense, useState } from 'react';
import { Loader2 } from 'lucide-react';
import { Layout } from './components/Layout';
import { SpecsListPage } from './components/pages/SpecsListPage';
import { PageType } from './lib/types';
import type { DebuggerExample } from './components/pages/debuggerExamples';
import { Toaster } from './components/ui/sonner';
import { ThemeProvider } from 'next-themes';

// The pages with a JSON editor load on first visit, so the Specs list opens without CodeMirror
// and the examples.
const SpecEditorPage = lazy(() =>
  import('./components/pages/SpecEditorPage').then((m) => ({ default: m.SpecEditorPage })),
);
const SpecTesterPage = lazy(() =>
  import('./components/pages/SpecTesterPage').then((m) => ({ default: m.SpecTesterPage })),
);
const WikiPage = lazy(() =>
  import('./components/pages/WikiPage').then((m) => ({ default: m.WikiPage })),
);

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
        <Suspense fallback={<PageLoading />}>
          {currentPage === 'list' && (
            <SpecsListPage onEditSpec={open('editor')} onDebugSpec={open('tester')} />
          )}
          {currentPage === 'editor' && (
            <SpecEditorPage specName={specName} onDebug={open('tester')} />
          )}
          {currentPage === 'tester' && <SpecTesterPage specName={specName} example={example} />}
          {currentPage === 'wiki' && <WikiPage onTryExample={tryExample} />}
        </Suspense>
      </Layout>
      <Toaster position="bottom-right" />
    </ThemeProvider>
  );
}

function PageLoading() {
  return (
    <div className="grid h-full place-items-center text-muted-foreground">
      <Loader2 className="size-5 animate-spin" aria-label="Loading" />
    </div>
  );
}
