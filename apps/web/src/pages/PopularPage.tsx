import { Navigate } from "react-router-dom";

/** Legacy Popular/Inicio URL — discovery lives on empty Search. */
export function PopularPage() {
  return <Navigate to="/search" replace />;
}
