import { ReactNode, useEffect, useState } from 'react';
import {
  BookOpen,
  Braces,
  Bug,
  FilePenLine,
  Layers,
  Monitor,
  Moon,
  PanelLeftClose,
  PanelLeftOpen,
  Sun,
} from 'lucide-react';
import { useTheme } from 'next-themes';
import { PageType } from '../lib/types';
import { useMediaQuery } from '../lib/hooks';
import { cn } from './ui/utils';
import { Tooltip, TooltipContent, TooltipTrigger } from './ui/tooltip';

interface LayoutProps {
  children: ReactNode;
  currentPage: PageType;
  onNavigate: (page: PageType) => void;
}

const SECTIONS: { label: string; items: { id: PageType; label: string; icon: typeof Layers }[] }[] =
  [
    {
      label: 'Workspace',
      items: [
        { id: 'list', label: 'Specs', icon: Layers },
        { id: 'editor', label: 'Editor', icon: FilePenLine },
        { id: 'tester', label: 'Debugger', icon: Bug },
      ],
    },
    { label: 'Learn', items: [{ id: 'wiki', label: 'Documentation', icon: BookOpen }] },
  ];

export function Layout({ children, currentPage, onNavigate }: LayoutProps) {
  const narrow = useMediaQuery('(max-width: 1279px)');
  const [collapsed, setCollapsed] = useState(
    () => localStorage.getItem('sidebar.collapsed') === 'true',
  );
  const compact = collapsed || narrow;

  useEffect(() => localStorage.setItem('sidebar.collapsed', String(collapsed)), [collapsed]);

  return (
    <div className="flex h-screen overflow-hidden bg-background">
      <aside
        className={cn(
          'flex shrink-0 flex-col border-r border-sidebar-border bg-sidebar text-sidebar-foreground transition-[width] duration-200',
          compact ? 'w-14' : 'w-60',
        )}
      >
        <div className={cn('flex h-14 items-center gap-2.5', compact ? 'justify-center' : 'px-4')}>
          <div className="grid size-8 shrink-0 place-items-center rounded-lg bg-gradient-to-br from-primary to-[oklch(0.6_0.2_310)] text-primary-foreground shadow-sm">
            <Braces className="size-4" />
          </div>
          {!compact && (
            <div className="leading-tight">
              <div className="text-sm font-semibold text-foreground">json2json</div>
              <div className="text-xs text-muted-foreground">Spec Studio</div>
            </div>
          )}
        </div>

        <nav className="flex-1 space-y-5 overflow-y-auto px-2 py-3">
          {SECTIONS.map((section) => (
            <div key={section.label} className="space-y-0.5">
              {!compact && (
                <div className="px-2.5 pb-1.5 text-[11px] font-medium tracking-wider text-muted-foreground uppercase">
                  {section.label}
                </div>
              )}
              {section.items.map((item) => (
                <NavItem
                  key={item.id}
                  label={item.label}
                  icon={item.icon}
                  active={currentPage === item.id}
                  compact={compact}
                  onClick={() => onNavigate(item.id)}
                />
              ))}
            </div>
          ))}
        </nav>

        <div className={cn('space-y-1 border-t border-sidebar-border p-2', compact && 'flex flex-col items-center')}>
          <ThemeSwitch compact={compact} />
          {!narrow && (
            <NavItem
              label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              icon={collapsed ? PanelLeftOpen : PanelLeftClose}
              compact={compact}
              onClick={() => setCollapsed(!collapsed)}
              muted
            />
          )}
        </div>
      </aside>

      <main className="flex min-w-0 flex-1 flex-col overflow-hidden">{children}</main>
    </div>
  );
}

interface NavItemProps {
  label: string;
  icon: typeof Layers;
  active?: boolean;
  compact: boolean;
  muted?: boolean;
  onClick: () => void;
}

function NavItem({ label, icon: Icon, active, compact, muted, onClick }: NavItemProps) {
  const button = (
    <button
      onClick={onClick}
      aria-label={compact ? label : undefined}
      aria-current={active ? 'page' : undefined}
      className={cn(
        'flex w-full items-center gap-2.5 rounded-md text-sm transition-colors outline-none focus-visible:ring-2 focus-visible:ring-sidebar-ring',
        compact ? 'size-9 justify-center' : 'h-8 px-2.5',
        active
          ? 'bg-sidebar-accent font-medium text-sidebar-accent-foreground'
          : 'hover:bg-sidebar-accent/60 hover:text-sidebar-accent-foreground',
        muted && !active && 'text-muted-foreground',
      )}
    >
      <Icon className={cn('size-4 shrink-0', active && 'text-sidebar-primary')} />
      {!compact && <span className="truncate">{label}</span>}
    </button>
  );

  if (!compact) return button;
  return (
    <Tooltip>
      <TooltipTrigger asChild>{button}</TooltipTrigger>
      <TooltipContent side="right">{label}</TooltipContent>
    </Tooltip>
  );
}

const THEMES = [
  { id: 'light', label: 'Light', icon: Sun },
  { id: 'dark', label: 'Dark', icon: Moon },
  { id: 'system', label: 'System', icon: Monitor },
];

function ThemeSwitch({ compact }: { compact: boolean }) {
  const { theme = 'system', setTheme } = useTheme();

  if (compact) {
    const index = THEMES.findIndex((t) => t.id === theme);
    const next = THEMES[(index + 1) % THEMES.length];
    const Icon = THEMES[index]?.icon ?? Monitor;
    return (
      <NavItem
        label={`Theme: ${THEMES[index]?.label ?? 'System'}`}
        icon={Icon}
        compact
        muted
        onClick={() => setTheme(next.id)}
      />
    );
  }

  return (
    <div role="radiogroup" aria-label="Theme" className="flex rounded-lg bg-sidebar-accent/60 p-0.5">
      {THEMES.map(({ id, label, icon: Icon }) => (
        <button
          key={id}
          role="radio"
          aria-checked={theme === id}
          aria-label={label}
          title={label}
          onClick={() => setTheme(id)}
          className={cn(
            'flex h-7 flex-1 items-center justify-center rounded-md text-muted-foreground transition-colors',
            theme === id ? 'bg-background text-foreground shadow-sm' : 'hover:text-foreground',
          )}
        >
          <Icon className="size-3.5" />
        </button>
      ))}
    </div>
  );
}
