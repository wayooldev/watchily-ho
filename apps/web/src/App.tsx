import { BrowserRouter, Route, Routes } from "react-router-dom";
import { AppProviders } from "@/components/app-providers";
import { AppShell } from "@/components/AppShell";
import { HomePage } from "@/pages/HomePage";
import { LibraryPage } from "@/pages/LibraryPage";
import { SearchPage } from "@/pages/SearchPage";
import { ListsPage } from "@/pages/ListsPage";
import { ListDetailPage } from "@/pages/ListDetailPage";
import { TitlePage } from "@/pages/TitlePage";
import { SettingsPage } from "@/pages/SettingsPage";
import { SignInPage } from "@/pages/SignInPage";
import { SignUpPage } from "@/pages/SignUpPage";
import { PopularPage } from "@/pages/PopularPage";

export default function App() {
  return (
    <BrowserRouter>
      <AppProviders>
        <Routes>
          <Route element={<AppShell />}>
            <Route path="/" element={<HomePage />} />
            <Route path="/library" element={<LibraryPage />} />
            <Route path="/search" element={<SearchPage />} />
            <Route path="/popular" element={<PopularPage />} />
            <Route path="/lists" element={<ListsPage />} />
            <Route path="/lists/all" element={<ListsPage />} />
            <Route path="/lists/:id" element={<ListDetailPage />} />
            <Route path="/title/:id" element={<TitlePage />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route path="/sign-in/*" element={<SignInPage />} />
            <Route path="/sign-up/*" element={<SignUpPage />} />
          </Route>
        </Routes>
      </AppProviders>
    </BrowserRouter>
  );
}
