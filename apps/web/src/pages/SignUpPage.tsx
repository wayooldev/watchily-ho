import { SignUp } from "@clerk/react";

export function SignUpPage() {
  return (
    <main className="container mx-auto flex max-w-6xl justify-center px-4 py-12 sm:px-6">
      <SignUp
        routing="path"
        path="/sign-up"
        signInUrl="/sign-in"
        forceRedirectUrl="/library"
        fallbackRedirectUrl="/library"
      />
    </main>
  );
}
