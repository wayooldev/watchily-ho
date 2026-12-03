import { useEffect, useState } from "react";
import { Download } from "lucide-react";
import { useTranslation } from "react-i18next";

type BeforeInstallPromptEvent = Event & {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed"; platform: string }>;
};

const DISMISS_KEY = "watchily.pwaInstallDismissed";

function isStandaloneDisplay(): boolean {
  if (typeof window === "undefined") return true;
  const mq = window.matchMedia?.("(display-mode: standalone)");
  if (mq?.matches) return true;
  // iOS Safari
  const nav = window.navigator as Navigator & { standalone?: boolean };
  return Boolean(nav.standalone);
}

function isTvEnvironment(): boolean {
  if (typeof window === "undefined") return true;
  const ua = navigator.userAgent || "";
  if (
    /webos|web0s|tizen|smart-?tv|netcast|webappmanager|hbbtv|lg browser|aft[a-z0-9]|silk|android.?tv/i.test(
      ua,
    )
  ) {
    return true;
  }
  const { pathname, searchParams } = new URL(window.location.href);
  if (pathname === "/tv" || pathname.startsWith("/tv/")) return true;
  if (searchParams.get("device") === "tv") return true;
  return false;
}

export function InstallPrompt() {
  const { t, i18n } = useTranslation();
  const [deferred, setDeferred] = useState<BeforeInstallPromptEvent | null>(
    null,
  );
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    if (typeof window === "undefined") return;
    if (isStandaloneDisplay() || isTvEnvironment()) return;
    if (localStorage.getItem(DISMISS_KEY) === "1") return;

    const onBeforeInstallPrompt = (event: Event) => {
      event.preventDefault();
      setDeferred(event as BeforeInstallPromptEvent);
      setVisible(true);
    };

    window.addEventListener("beforeinstallprompt", onBeforeInstallPrompt);
    return () =>
      window.removeEventListener("beforeinstallprompt", onBeforeInstallPrompt);
  }, []);

  if (!visible || !deferred) return null;

  const isEs = i18n.language?.startsWith("es");
  const title = isEs ? "Instalar Watchily" : "Install Watchily";
  const body = isEs
    ? "Añádela a tu pantalla de inicio para abrirla como app."
    : "Add it to your home screen to open it like an app.";
  const installLabel =
    t("common.install", { defaultValue: isEs ? "Instalar" : "Install" }) ||
    (isEs ? "Instalar" : "Install");
  const laterLabel = isEs ? "Ahora no" : "Not now";

  const dismiss = () => {
    localStorage.setItem(DISMISS_KEY, "1");
    setVisible(false);
    setDeferred(null);
  };

  const install = async () => {
    try {
      await deferred.prompt();
      await deferred.userChoice;
    } catch {
      // user dismissed native sheet
    } finally {
      setVisible(false);
      setDeferred(null);
    }
  };

  return (
    <div
      role="dialog"
      aria-label={title}
      className="fixed inset-x-0 bottom-0 z-100 flex justify-center px-4 pb-[max(1rem,env(safe-area-inset-bottom))]"
    >
      <div className="mb-2 flex w-full max-w-md items-center gap-3 rounded-xl border border-white/10 bg-zinc-900/95 px-4 py-3 shadow-lg backdrop-blur-md">
        <div className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-primary/15 text-primary">
          <Download className="size-5" aria-hidden />
        </div>
        <div className="min-w-0 flex-1">
          <p className="text-sm font-semibold text-foreground">{title}</p>
          <p className="text-xs text-muted-foreground">{body}</p>
        </div>
        <div className="flex shrink-0 flex-col gap-1.5 sm:flex-row">
          <button
            type="button"
            onClick={dismiss}
            className="rounded-lg px-2.5 py-1.5 text-xs text-muted-foreground hover:text-foreground"
          >
            {laterLabel}
          </button>
          <button
            type="button"
            onClick={() => void install()}
            className="rounded-lg bg-primary px-3 py-1.5 text-xs font-medium text-primary-foreground hover:bg-primary/90"
          >
            {installLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
