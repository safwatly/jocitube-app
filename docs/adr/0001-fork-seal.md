# ADR 0001: Fork Seal as the JociTube baseline

- Status: Accepted
- Date: 2026-11-27
- Decision makers: Modi (Safwat Samaha); recorded by DYV

## Context

JociTube needs an Android YouTube (and other site) downloader with SnapTube-like flows, multiple playlists, an SD-card manager for low-end players such as the JOC radio, a four-look theme switcher, JSON import/export, and an optional AI organize step. Building that stack from scratch would be slow and risky. Seal (https://github.com/JunkFood02/Seal) already ships Kotlin/Compose, yt-dlp, and ffmpeg under GPL-3.0.

## Decision

Fork Seal v1.13.1 (upstream commit a2d7e5d5819d0aa8b4f5dbb906731da283a28ed1) into the private repository safwatly/jocitube-app.

- Keep the upstream GPL-3.0 LICENSE unchanged. JociTube is a derivative work and stays GPL-3.0.
- Keep source available for the app and for our modifications. Attribute Seal and its authors (JunkFood02 and contributors) in the README and in this ADR.
- Use a new `applicationId` (`com.safwatly.jocitube`) so JociTube can be installed beside the official Seal app. Do not rename the Kotlin package or Gradle namespace unless a later slice truly needs it.
- Track upstream with a git remote named `upstream` pointing at https://github.com/JunkFood02/Seal.git. Prefer merging or cherry-picking published Seal releases over ad-hoc copies. Revisit Seal 2.x only after a stable upstream release is reviewed.
- This repository's `main` is the baseline import. Feature work lands on branches and pull requests; `main` is not updated without an explicit OK to merge.

## Work split (8 slices)

The real-app build is split into eight slices so each job stays small:

1. Fork, rebrand, and CI (this change): import Seal v1.13.1, rename the visible app, new applicationId, arm64 debug APK workflow.
2. SnapTube-like UI shell and navigation (UX-SPEC-v2).
3. Multiple playlists and the numbered prefix scheme.
4. SD card manager: Storage Access Framework, free space, reorder, FAT write-order copy.
5. Four-look theme switcher (ember, cream, neon, chrome) per LOOKS-SPEC-v5.
6. JSON import/export of playlists, projects, and the SD file tree.
7. Low-end player profile: MP3 CBR 128–192 kbps, 44.1 kHz, ID3v2.3, short Latin filenames, FAT32.
8. Optional AI search and organize (off by default; OpenAI-compatible or local; diff preview; no auto-delete).

## Consequences

- We inherit Seal's architecture, dependencies, and GPL obligations, including offering source with any distributed APK.
- We also inherit upstream bugs and must budget time to track Seal releases.
- Until a token with the GitHub `workflow` scope can add files under `.github/workflows/`, CI YAML lives in `docs/ci/` (ours) and `docs/upstream-workflows/` (Seal's originals).
