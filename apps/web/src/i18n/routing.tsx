import Link from "@/shims/next-link";
import {
  usePathname as useNavPathname,
  useRouter as useNavRouter,
} from "@/shims/next-navigation";

export type AppLocale = "en" | "es";

export function localizedPath(path: string, _locale?: AppLocale | string) {
  if (!path.startsWith("/")) return `/${path}`;
  // Vite app has no /en|/es URL prefixes (i18n is client-side only).
  return path.replace(/^\/(en|es)(?=\/|$)/, "") || "/";
}

export function isAppLocale(value: string): value is AppLocale {
  return value === "en" || value === "es";
}

export { Link };
export const usePathname = useNavPathname;
export function useRouter() {
  const router = useNavRouter();
  return {
    ...router,
    replace: (href: string, _opts?: { locale?: AppLocale }) =>
      router.replace(href),
    push: (href: string, _opts?: { locale?: AppLocale }) => router.push(href),
  };
}
