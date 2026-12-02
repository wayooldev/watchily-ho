/** Legacy import surface — auth is Clerk; keep stub for leftover imports. */
export function createClient(): never {
  throw new Error(
    "Supabase client removed. Use Clerk + /api (authFetch) instead.",
  );
}
