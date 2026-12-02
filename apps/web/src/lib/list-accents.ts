export type ListAccent = {
  border: string;
  fill: string;
  fillHover: string;
  glow: string;
  badge: string;
};

const ACCENTS: ListAccent[] = [
  {
    border: "rgba(59,130,246,0.9)",
    fill: "rgba(59,130,246,0.08)",
    fillHover: "rgba(59,130,246,0.14)",
    glow: "rgba(59,130,246,0.25)",
    badge: "border-blue-400/40 bg-blue-500/15 text-blue-100",
  },
  {
    border: "rgba(168,85,247,0.9)",
    fill: "rgba(168,85,247,0.08)",
    fillHover: "rgba(168,85,247,0.14)",
    glow: "rgba(168,85,247,0.25)",
    badge: "border-purple-400/40 bg-purple-500/15 text-purple-100",
  },
  {
    border: "rgba(34,197,94,0.9)",
    fill: "rgba(34,197,94,0.08)",
    fillHover: "rgba(34,197,94,0.14)",
    glow: "rgba(34,197,94,0.25)",
    badge: "border-emerald-400/40 bg-emerald-500/15 text-emerald-100",
  },
  {
    border: "rgba(249,115,22,0.9)",
    fill: "rgba(249,115,22,0.08)",
    fillHover: "rgba(249,115,22,0.14)",
    glow: "rgba(249,115,22,0.25)",
    badge: "border-orange-400/40 bg-orange-500/15 text-orange-100",
  },
  {
    border: "rgba(236,72,153,0.9)",
    fill: "rgba(236,72,153,0.08)",
    fillHover: "rgba(236,72,153,0.14)",
    glow: "rgba(236,72,153,0.25)",
    badge: "border-pink-400/40 bg-pink-500/15 text-pink-100",
  },
  {
    border: "rgba(14,165,233,0.9)",
    fill: "rgba(14,165,233,0.08)",
    fillHover: "rgba(14,165,233,0.14)",
    glow: "rgba(14,165,233,0.25)",
    badge: "border-sky-400/40 bg-sky-500/15 text-sky-100",
  },
];

export function accentForIndex(index: number): ListAccent {
  return ACCENTS[index % ACCENTS.length]!;
}
