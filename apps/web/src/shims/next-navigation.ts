import {
  useNavigate,
  useLocation,
  useParams as useRRParams,
  useSearchParams as useRRSearchParams,
} from "react-router-dom";

export function useRouter() {
  const navigate = useNavigate();
  const location = useLocation();
  return {
    push: (href: string) => {
      void navigate(href);
    },
    replace: (href: string) => {
      void navigate(href, { replace: true });
    },
    back: () => {
      void navigate(-1);
    },
    forward: () => {
      void navigate(1);
    },
    refresh: () => {
      void navigate(0);
    },
    prefetch: async (_href: string) => undefined,
    pathname: location.pathname,
  };
}

export function usePathname() {
  return useLocation().pathname;
}

export function useSearchParams() {
  const [params] = useRRSearchParams();
  return params;
}

export function useParams<
  T extends Record<string, string | undefined> = Record<
    string,
    string | undefined
  >,
>() {
  return useRRParams() as Readonly<T>;
}

export function redirect(url: string): never {
  if (typeof window !== "undefined") {
    window.location.href = url;
  }
  throw new Error(`redirect:${url}`);
}

export function notFound() {
  throw new Error("NEXT_NOT_FOUND");
}
