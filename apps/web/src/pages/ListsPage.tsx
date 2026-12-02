import { Navigate } from "react-router-dom";

/** Lists index redirects to library (same as product UX). */
export function ListsPage() {
  return <Navigate to="/library" replace />;
}
