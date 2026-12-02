import type { ScriptHTMLAttributes } from "react";

export default function Script(props: ScriptHTMLAttributes<HTMLScriptElement>) {
  return <script {...props} />;
}
