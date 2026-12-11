import { ReactNode } from 'react';
import { Check, Copy, WandSparkles, CircleAlert } from 'lucide-react';
import { toast } from 'sonner@2.0.3';
import { cn } from '../ui/utils';
import { Button } from '../ui/button';
import { Tooltip, TooltipContent, TooltipTrigger } from '../ui/tooltip';
import { describeSize, parseJson, pretty } from '../../lib/json';
import { JsonEditor } from './JsonEditor';
import type { PathHighlight } from './highlight';

interface JsonPaneProps {
  /** Small label before the title, e.g. the step number in the debugger. */
  badge?: ReactNode;
  title: string;
  hint?: string;
  value: string;
  onChange?: (value: string) => void;
  placeholder?: string;
  /** Extra header actions, before Format and Copy. */
  actions?: ReactNode;
  /** Header actions after Format and Copy, such as collapsing or closing the pane. */
  trailing?: ReactNode;
  /** Replaces the editor, e.g. an empty or error state. */
  children?: ReactNode;
  /** Replaces the status line. */
  status?: ReactNode;
  className?: string;
  highlights?: PathHighlight[];
  onPointerPath?: (path: string | null, action: 'hover' | 'click') => void;
}

/** A titled JSON editor with Format and Copy, and a status line saying whether the JSON parses. */
export function JsonPane({
  badge,
  title,
  hint,
  value,
  onChange,
  placeholder,
  actions,
  trailing,
  children,
  status,
  className,
  highlights,
  onPointerPath,
}: JsonPaneProps) {
  const parsed = value.trim() ? parseJson(value) : null;
  const editable = !!onChange;

  const format = () => parsed?.ok && onChange?.(pretty(parsed.value));
  const copy = () =>
    navigator.clipboard.writeText(value).then(() => toast.success(`${title} copied`));

  return (
    <section
      aria-label={title}
      className={cn('flex h-full min-h-0 flex-col bg-card', className)}
    >
      <header className="flex h-11 shrink-0 items-center gap-2 border-b px-3">
        {badge}
        <h2 className="shrink-0 text-sm font-semibold tracking-tight">{title}</h2>
        {/* The hint gives way first, so the actions stay whole. */}
        {hint && <span className="shrink-[100] truncate text-xs text-muted-foreground">{hint}</span>}
        <div className="ml-auto flex min-w-0 items-center gap-0.5 overflow-hidden">{actions}</div>
        {/* The pane's own buttons never shrink, so they stay in reach in a narrow pane. */}
        <div className="flex shrink-0 items-center gap-0.5">
          {editable && (
            <IconAction label="Format" onClick={format} disabled={!parsed?.ok}>
              <WandSparkles />
            </IconAction>
          )}
          {!children && (
            <IconAction label="Copy" onClick={copy} disabled={!value}>
              <Copy />
            </IconAction>
          )}
          {trailing}
        </div>
      </header>

      <div className="relative min-h-0 flex-1 overflow-hidden">
        {children ?? (
          <JsonEditor
            ariaLabel={title}
            value={value}
            onChange={onChange}
            readOnly={!editable}
            placeholder={placeholder}
            highlights={highlights}
            onPointerPath={onPointerPath}
          />
        )}
      </div>

      <footer className="flex h-8 shrink-0 items-center gap-1.5 border-t px-3 text-xs text-muted-foreground">
        {status ??
          (parsed === null ? (
            <span>Empty</span>
          ) : parsed.ok ? (
            <>
              <Check className="size-3.5 text-success" />
              <span>Valid JSON</span>
              <span className="ml-auto tabular-nums">{describeSize(value)}</span>
            </>
          ) : (
            <>
              <CircleAlert className="size-3.5 shrink-0 text-destructive" />
              <span className="truncate text-destructive" title={parsed.error}>
                {parsed.error}
              </span>
            </>
          ))}
      </footer>
    </section>
  );
}

interface IconActionProps {
  label: string;
  onClick: () => void;
  disabled?: boolean;
  children: ReactNode;
}

export function IconAction({ label, onClick, disabled, children }: IconActionProps) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <Button
          variant="ghost"
          size="icon"
          aria-label={label}
          onClick={onClick}
          disabled={disabled}
          className="size-7 shrink-0 text-muted-foreground hover:text-foreground [&_svg]:size-3.5"
        >
          {children}
        </Button>
      </TooltipTrigger>
      <TooltipContent>{label}</TooltipContent>
    </Tooltip>
  );
}
