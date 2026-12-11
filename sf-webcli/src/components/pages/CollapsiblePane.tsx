import { useState } from 'react';
import { ChevronDown, ChevronRight, Minimize2, X } from 'lucide-react';
import { usePanelRef } from 'react-resizable-panels';
import { IconAction } from '../json/JsonPane';
import { cn } from '../ui/utils';

/** How narrow (or short) a collapsed pane is: as tall as a pane header. */
export const COLLAPSED_SIZE = '44px';

/** A collapsible Panel's ref, whether it is collapsed, and a toggle for its header button. */
export function useCollapsiblePanel() {
  const panelRef = usePanelRef();
  const [collapsed, setCollapsed] = useState(false);
  return {
    panelRef,
    collapsed,
    onResize: () => setCollapsed(panelRef.current?.isCollapsed() ?? false),
    collapse: () => panelRef.current?.collapse(),
    expand: () => panelRef.current?.expand(),
  };
}

/** The header button that collapses a pane. */
export function CollapseButton({ title, onClick }: { title: string; onClick: () => void }) {
  return (
    <IconAction label={`Collapse ${title}`} onClick={onClick}>
      <Minimize2 />
    </IconAction>
  );
}

/** The header button that closes an optional pane; its toggle in the toolbar opens it again. */
export function CloseButton({ title, onClick }: { title: string; onClick: () => void }) {
  return (
    <IconAction label={`Close ${title}`} onClick={onClick}>
      <X />
    </IconAction>
  );
}

/**
 * What a collapsed pane shows: its title, as a strip that expands it on click. [across] when the
 * panes sit side by side, so the strip is narrow and its title runs down.
 */
export function CollapsedPane({
  title,
  badge,
  across,
  onExpand,
}: {
  title: string;
  badge?: React.ReactNode;
  across: boolean;
  onExpand: () => void;
}) {
  const Icon = across ? ChevronRight : ChevronDown;
  return (
    <button
      type="button"
      onClick={onExpand}
      aria-label={`Expand ${title}`}
      title={`Expand ${title}`}
      className={cn(
        'flex size-full items-center gap-2 overflow-hidden bg-card text-sm font-semibold tracking-tight transition-colors hover:bg-accent',
        across ? 'flex-col pt-3' : 'px-3',
      )}
    >
      <Icon className="size-4 shrink-0 text-muted-foreground" />
      {badge}
      <span className={cn('whitespace-nowrap', across && '[writing-mode:vertical-rl]')}>{title}</span>
    </button>
  );
}
