import { useEffect, useState } from "react";
import { apiFetch } from "@/lib/api";

type PairStart = { code: string; expires_at: string };

export function TvApp() {
  const [code, setCode] = useState<string | null>(null);
  const [status, setStatus] = useState("idle");
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    let timer: number | undefined;
    (async () => {
      try {
        const started = await apiFetch<PairStart>("/api/auth/pair/start", {
          method: "POST",
        });
        if (cancelled) return;
        setCode(started.code);
        setStatus("pending");
        timer = window.setInterval(async () => {
          try {
            const st = await apiFetch<{ status: string }>(
              `/api/auth/pair/status?code=${encodeURIComponent(started.code)}`,
            );
            setStatus(st.status);
            if (st.status === "claimed") {
              const ex = await apiFetch<{ ticket: string }>(
                "/api/auth/pair/exchange",
                {
                  method: "POST",
                  body: JSON.stringify({ code: started.code }),
                },
              );
              setStatus(ex.ticket ? "ready" : "claimed");
              if (timer) window.clearInterval(timer);
            }
          } catch (e) {
            setError(e instanceof Error ? e.message : "poll error");
          }
        }, 2500);
      } catch (e) {
        setError(e instanceof Error ? e.message : "start error");
      }
    })();
    return () => {
      cancelled = true;
      if (timer) window.clearInterval(timer);
    };
  }, []);

  return (
    <main
      className="min-h-screen p-10 text-slate-50"
      style={{
        background:
          "radial-gradient(ellipse 100% 60% at 50% -5%, rgba(56,120,255,0.45) 0%, transparent 68%), linear-gradient(180deg, #0b1120 0%, #05070d 100%)",
      }}
    >
      <h1 className="text-5xl font-bold">Watchily TV</h1>
      <p className="mt-4 text-xl opacity-80">
        Enter this code on your phone or web
      </p>
      <div className="mt-10 text-7xl font-mono tracking-[0.35em]">
        {code ?? "······"}
      </div>
      <p className="mt-6 text-lg opacity-70">Status: {status}</p>
      {error ? <p className="mt-4 text-red-300">{error}</p> : null}
    </main>
  );
}
