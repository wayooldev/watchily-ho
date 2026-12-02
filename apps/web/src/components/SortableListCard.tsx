import { useState } from "react";
import { Link } from "react-router-dom";
import { useSortable } from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";
import { GripVertical } from "lucide-react";
import type { ListAccent } from "@/lib/list-accents";

type Props = {
  id: string;
  name: string;
  isPublic: boolean;
  count: number;
  accent: ListAccent;
  titlesLabel: string;
  publicLabel: string;
  privateLabel: string;
};

export function SortableListCard({
  id,
  name,
  isPublic,
  count,
  accent,
  titlesLabel,
  publicLabel,
  privateLabel,
}: Props) {
  const [hovered, setHovered] = useState(false);
  const {
    attributes,
    listeners,
    setNodeRef,
    transform,
    transition,
    isDragging,
  } = useSortable({ id });

  const style = {
    transform: CSS.Transform.toString(transform),
    transition,
    borderColor: hovered || isDragging ? accent.border : undefined,
    backgroundColor: hovered || isDragging ? accent.fillHover : accent.fill,
    boxShadow:
      hovered || isDragging ? `0 0 22px 3px ${accent.glow}` : undefined,
    opacity: isDragging ? 0.92 : 1,
    zIndex: isDragging ? 20 : undefined,
  } as const;

  return (
    <div
      ref={setNodeRef}
      style={style}
      className="group relative flex flex-col justify-between rounded-xl border border-white/10 p-5 transition-all duration-200"
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
    >
      <div
        className="absolute inset-x-0 top-0 h-0.5 rounded-t-xl transition-opacity duration-200"
        style={{
          background: `linear-gradient(90deg, transparent, ${accent.border}, transparent)`,
          opacity: hovered || isDragging ? 1 : 0.45,
        }}
      />

      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0 flex-1">
          <div className="mb-2 flex items-center gap-1">
            <button
              type="button"
              className="rounded p-1 text-muted-foreground hover:bg-white/5 hover:text-foreground"
              aria-label="Drag to reorder"
              {...attributes}
              {...listeners}
            >
              <GripVertical className="h-4 w-4" />
            </button>
            <span
              className={`rounded-full border px-2 py-0.5 text-xs font-bold ${accent.badge}`}
            >
              {count} {titlesLabel}
            </span>
          </div>
          <Link to={`/lists/${id}`} className="block min-w-0">
            <h2 className="truncate font-semibold text-foreground/85 transition-colors group-hover:text-foreground">
              {name}
            </h2>
            <p className="mt-0.5 text-sm text-muted-foreground">
              {isPublic ? publicLabel : privateLabel}
            </p>
          </Link>
        </div>
      </div>
    </div>
  );
}
