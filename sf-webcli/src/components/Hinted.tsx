import { ReactNode, useState } from 'react';
import { Info } from 'lucide-react';
import { Tooltip, TooltipContent, TooltipTrigger } from './ui/tooltip';

/** A control followed by an (i) icon that says what it does. */
export function Hinted({ hint, children }: { hint: string; children: ReactNode }) {
  const [open, setOpen] = useState(false);
  return (
    <span className="inline-flex items-center gap-0.5">
      {children}
      <Tooltip open={open} onOpenChange={setOpen}>
        <TooltipTrigger asChild>
          <button
            type="button"
            aria-label={hint}
            // Radix closes a tooltip on click; on this icon, and on touch, a click is to read it.
            onClick={(event) => {
              event.preventDefault();
              setOpen(true);
            }}
            className="rounded-full p-0.5 text-muted-foreground outline-none hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring"
          >
            <Info className="size-3.5" />
          </button>
        </TooltipTrigger>
        <TooltipContent className="max-w-64">{hint}</TooltipContent>
      </Tooltip>
    </span>
  );
}
