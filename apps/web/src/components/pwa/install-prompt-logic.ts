export const PWA_INSTALL_DISMISS_KEY = "watchily.pwaInstallDismissed";

export type InstallHintKind = "native" | "ios" | "android-manual" | "generic";

export function isStandaloneDisplay(input: {
  displayModeStandalone: boolean;
  navigatorStandalone?: boolean;
}): boolean {
  return input.displayModeStandalone || Boolean(input.navigatorStandalone);
}

export function isTvInstallEnvironment(input: {
  userAgent: string;
  pathname: string;
  deviceParam: string | null;
}): boolean {
  if (
    /webos|web0s|tizen|smart-?tv|netcast|webappmanager|hbbtv|lg browser|aft[a-z0-9]|silk|android.?tv/i.test(
      input.userAgent,
    )
  ) {
    return true;
  }
  if (input.pathname === "/tv" || input.pathname.startsWith("/tv/"))
    return true;
  if (input.deviceParam === "tv") return true;
  return false;
}

export function isIosInstallSurface(input: {
  userAgent: string;
  platform?: string;
  maxTouchPoints?: number;
}): boolean {
  if (/iphone|ipad|ipod/i.test(input.userAgent)) return true;
  return input.platform === "MacIntel" && (input.maxTouchPoints ?? 0) > 1;
}

export function isMobileInstallSurface(input: {
  userAgent: string;
  viewportWidth: number;
  tv: boolean;
}): boolean {
  if (input.tv) return false;
  if (/android|iphone|ipad|ipod|mobile/i.test(input.userAgent)) return true;
  return input.viewportWidth > 0 && input.viewportWidth <= 768;
}

export function shouldShowInstallPrompt(input: {
  standalone: boolean;
  tv: boolean;
  dismissed: boolean;
  mobile: boolean;
  canNativePrompt: boolean;
}): boolean {
  if (input.standalone || input.tv || input.dismissed) return false;
  return input.mobile || input.canNativePrompt;
}

export function installHintKind(input: {
  userAgent: string;
  platform?: string;
  maxTouchPoints?: number;
  canNativePrompt: boolean;
}): InstallHintKind {
  if (input.canNativePrompt) return "native";
  if (isIosInstallSurface(input)) return "ios";
  if (/android/i.test(input.userAgent)) return "android-manual";
  return "generic";
}
