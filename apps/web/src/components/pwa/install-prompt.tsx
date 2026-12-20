import { useEffect, useState } from "react";
import { Download } from "lucide-react";
import { useTranslation } from "react-i18next";
import {
  PWA_INSTALL_DISMISS_KEY,
  installHintKind,
  isMobileInstallSurface,
  isStandaloneDisplay,
  isTvInstallEnvironment,
  shouldShowInstallPrompt,
} from "@/components/pwa/install-prompt-logic";

type BeforeInstallPromptEvent = Event & {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed"; platform: string }>;
};

function readStandalone(): boolean {
  if (typeof window === "undefined") return true;
  const nav = window.navigator as Navigator & { standalone?: boolean };
  return isStandaloneDisplay({
    displayModeStandalone: Boolean(
      window.matchMedia?.("(display-mode: standalone)").matches,
    ),
    navigatorStandalone: nav.standalone,
  });
}

function readTv(): boolean {
  if (typeof window === "undefined") return true;
  const { pathname, searchParams } = new URL(window.location.href);
  return isTvInstallEnvironment({
    userAgent: navigator.userAgent || "",
    pathname,
    deviceParam: searchParams.get("device"),
  });
}

function readMobile(): boolean {
  if (typeof window === "undefined") return false;
  return isMobileInstallSurface({
    userAgent: navigator.userAgent || "",
    viewportWidth: window.innerWidth,
    tv: readTv(),
  });
}

export function InstallPrompt() {
  const { t, i18n } = useTranslation();
  const [deferred, setDeferred] = useState<BeforeInstallPromptEvent | null>(
    null,
  );
  const [dismissed, setDismissed] = useState(false);
  const [standalone, setStandalone] = useState(true);
  const [tv, setTv] = useState(true);
  const [mobile, setMobile] = useState(false);

  useEffect(() => {
    if (typeof window === "undefined") return;
    setStandalone(readStandalone());
    setTv(readTv());
    setMobile(readMobile());
    setDismissed(localStorage.getItem(PWA_INSTALL_DISMISS_KEY) === "1");

    const onBeforeInstallPrompt = (event: Event) => {
      event.preventDefault();
      setDeferred(event as BeforeInstallPromptEvent);
    };

    window.addEventListener("beforeinstallprompt", onBeforeInstallPrompt);
    return () =>
      window.removeEventListener("beforeinstallprompt", onBeforeInstallPrompt);
  }, []);

  const visible = shouldShowInstallPrompt({
    standalone,
    tv,
    dismissed,
    mobile,
    canNativePrompt: Boolean(deferred),
  });

  if (!visible) return null;

  const isEs = i18n.language?.startsWith("es");
  const hint = installHintKind({
    userAgent: typeof navigator === "undefined" ? "" : navigator.userAgent,
    platform: typeof navigator === "undefined" ? undefined : navigator.platform,
    maxTouchPoints:
      typeof navigator === "undefined" ? 0 : navigator.maxTouchPoints,
    canNativePrompt: Boolean(deferred),
  });
  const title = isEs ? "Instalar Watchily" : "Install Watchily";
  const body = (() => {
    switch (hint) {
      case "native":
        return isEs
          ? "Añádela a tu pantalla de inicio para abrirla como app."
          : "Add it to your home screen to open it like an app.";
      case "ios":
        return isEs
          ? "Toca Compartir y luego Añadir a pantalla de inicio."
          : "Tap Share, then Add to Home Screen.";
      case "android-manual":
        return isEs
          ? "Abre el menú del navegador y elige Instalar app o Añadir a pantalla de inicio."
          : "Open the browser menu and choose Install app or Add to Home screen.";
      case "generic":
        return isEs
          ? "Instálala desde el menú del navegador para abrirla como app."
          : "Install it from the browser menu to open it like an app.";
      default: {
        const exhaustive: never = hint;
        return exhaustive;
      }
    }
  })();
  const installLabel =
    t("common.install", { defaultValue: isEs ? "Instalar" : "Install" }) ||
    (isEs ? "Instalar" : "Install");
  const laterLabel = isEs ? "Ahora no" : "Not now";

  const dismiss = () => {
    localStorage.setItem(PWA_INSTALL_DISMISS_KEY, "1");
    setDismissed(true);
    setDeferred(null);
  };

  const install = async () => {
    if (!deferred) return;
    try {
      await deferred.prompt();
      await deferred.userChoice;
    } catch {
      // user dismissed native sheet
    } finally {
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
          {deferred ? (
            <button
              type="button"
              onClick={() => void install()}
              className="rounded-lg bg-primary px-3 py-1.5 text-xs font-medium text-primary-foreground hover:bg-primary/90"
            >
              {installLabel}
            </button>
          ) : null}
        </div>
      </div>
    </div>
  );
}
