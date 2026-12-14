# IronPulse website

Astro + React islands landing page and short docs for IronPulse, following the
CalcSuite / AndroidForge site pattern: pastel-blue dark theme, real app icon,
current-build phone screenshots in glass device frames, a screenshot rail, and
a short docs page (CSS mocks only there — no screenshots in docs).

## Develop

    npm install
    npm run dev        # http://localhost:4321/IronPulse/
    npm run build      # -> dist/
    npm run preview

The Astro base path is `/IronPulse` (override with `BASE_PATH` for local root
previews). Every component normalizes `BASE_URL` with a trailing slash before
concatenating asset paths.

## Assets

- `public/favicon.png` — the real launcher icon (`mipmap-xxxhdpi/ic_launcher.webp`), never invented art.
- `public/screenshots/*.webp` — current-build captures from the POCO X4 GT (Internal tree),
  downscaled to 720px wide WebP. Refresh these from fresh captures whenever the UI changes;
  do not reuse stale README/GithubRelease shots (they lag the app version).

## Deploy (GitHub Pages, public repo)

1. Copy this `website/` folder into the public repo root (`JuggyBob/IronPulse`),
   preserving untracked/ignored files there (signing material etc. stay untouched).
2. Copy `deploy/pages.yml` to `.github/workflows/pages.yml` in the public repo.
3. Push to `main` on the public repo (explicit public-release instruction required
   by the internal repo rules — this is a release operation, do it deliberately).
4. Enable Pages in repo Settings -> Pages -> Source: GitHub Actions.
5. Verify https://juggybob.github.io/IronPulse/ and /docs/ return 200 and every
   /IronPulse/screenshots/* and favicon asset loads, then set the repo Website
   field: `gh repo edit --homepage https://juggybob.github.io/IronPulse/`
