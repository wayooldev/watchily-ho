# vite-bun-web Specification

## Purpose
Defines the Vercel-hosted Vite web app built and developed with Bun, preserving Watchily look and feel while talking only to the Go API.

## Requirements

### Requirement: Bun is the frontend toolchain
The web package MUST use Bun for dependency install and for the primary `dev`, `build`, and unit-test scripts, with a committed Bun lockfile.

#### Scenario: Production build via Bun
- **WHEN** CI or a developer runs the web production build script
- **THEN** the command runs under Bun and produces static assets deployable to Vercel

### Requirement: Web app authenticates with Clerk and calls Go API
The web app MUST sign users in via Clerk on the Vercel origin and MUST call the Go API with a Clerk session token for personalized data (library, lists, settings).

#### Scenario: Signed-in library load
- **WHEN** a signed-in user opens the library route in a real browser
- **THEN** the UI loads that user's library data from the Go API without Next.js server components

### Requirement: Visual parity with current web UI
The migrated web UI MUST reuse the established design tokens and composition patterns (container centering, title tiles, header/footer alignment) so library, search, title detail, and settings remain recognizably the same product.

#### Scenario: Library first paint parity
- **WHEN** a reviewer compares pre-migration and post-migration library screenshots for the same account
- **THEN** layout, typography, and color tokens match within agreed visual QA (no unintentional theme reset)

### Requirement: No Next.js runtime on Vercel frontend
Production frontend hosting MUST NOT execute Next.js App Router, RSC data loaders, or Next API routes; Vercel serves the Vite build (plus optional `/api` rewrite to the Go host).

#### Scenario: Frontend deploy artifact
- **WHEN** the Vercel production deployment for the web app is inspected
- **THEN** it is a Vite/Bun static (or SPA) build, not a Next.js server deployment

### Requirement: PWA start URL is the landing
The installable web app manifest MUST set `start_url` to `/`. Authenticated sessions visiting `/` MUST redirect to `/library`. Unauthenticated sessions MUST see the marketing/login home. Manifest shortcuts MAY keep Search and Library; they MUST NOT designate Popular as the primary launch destination.

#### Scenario: Manifest start URL
- **WHEN** the production `manifest.webmanifest` is inspected
- **THEN** `start_url` is `/`

### Requirement: Title tiles show posters when API provides them
When a title payload includes a poster URL that begins with `http`, the web UI MUST render that image on library and search/discovery tiles (not a perpetual skeleton and not initials-only while a valid poster URL is present).

#### Scenario: Hydrated library tile
- **WHEN** library boot or enrich returns a title with `poster` starting with `http`
- **THEN** the corresponding tile displays that poster image

#### Scenario: Discovery tile with poster
- **WHEN** empty-search popular results include titles with `poster` starting with `http`
- **THEN** those tiles display the posters
