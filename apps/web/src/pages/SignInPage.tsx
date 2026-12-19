import { SignIn } from "@clerk/react";

export function SignInPage() {
  return (
    <main className="container mx-auto flex max-w-6xl justify-center px-4 py-12 sm:px-6">
      <SignIn
        routing="path"
        path="/sign-in"
        signUpUrl="/sign-up"
        forceRedirectUrl="/library"
        fallbackRedirectUrl="/library"
      />
    </main>
  );
}
