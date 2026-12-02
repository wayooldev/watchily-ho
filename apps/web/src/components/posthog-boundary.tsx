import type { ReactNode } from "react";
export function PostHogBoundary({ children }: { children: ReactNode }) {
  return <>{children}</>;
}
