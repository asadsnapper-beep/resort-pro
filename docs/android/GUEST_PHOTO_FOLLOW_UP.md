# Guest photo follow-up

Status: deferred on 22 November 2026. Finish the other MVP screens first.

## What exists now

The separate offline UI preview has optional guest-portrait and ID-document
camera and gallery controls. A portrait can be previewed, replaced, or removed.
The preview keeps selected files temporarily in the app-private cache and
cleans them when the flow ends. The preview's simulated backend blocks writes;
it does not upload photos or create bookings. The portrait control is absent
from release builds.

The regular walk-in flow already has ID-document upload code, but the preview
does not establish production readiness. The guest portrait has no verified
server-side storage or retrieval flow in this checkout. Do not file a portrait
as an ID document merely to make it upload.

## Before implementing real guest portraits

1. Decide whether portraits are optional, how consent is recorded, retention and
   deletion rules, and which roles may capture, view, replace, or delete them.
   Confirm how ID front/back images should be handled separately.
2. Specify a private, tenant-scoped portrait storage and API contract. Enforce
   authorization server-side, protect URLs, validate file type and size, and
   define upload failure and retry behavior without duplicating bookings.
3. Connect the real Android check-in flow only after that contract exists.
   Keep portraits and ID documents separate and explain partial upload failure.
4. Verify using synthetic images and a dedicated non-production account:
   successful and failed uploads, retries, role and tenant isolation, deletion,
   app lifecycle cleanup, and what happens after booking creation.
5. Confirm retention, privacy notice, and release requirements before using
   real guest photos. Never place guest images in logs or public galleries.

## Verification already performed

On the S21 offline preview, the portrait camera and picker opened and were
cancelled without capturing a personal image. A device UI test used a synthetic
bitmap to verify preview and removal. Unit tests covered replacement, invalid
files and screen-exit cleanup. Real photo upload, server-side retention, and
real-account end-to-end behavior remain unverified.

The current work is uncommitted on the remote preview branches; it is not a
production deployment or a merged release.
