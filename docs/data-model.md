Moved from CLAUDE.md on 2026-12-23.

## Firestore collections and pairIdOf

Collections: `attendees` (doc ID = the
attendee's own ID), `events`, `registrations` (links the other two via
`personId`/`eventId` reference fields, not embedded data),
`contactRequests` (doc ID = `pairIdOf(authUidA, authUidB)`: the two
Firebase Auth UIDs sorted and joined by `_`, so either side finds the same
document), and `conversations/{pairId}/messages` (same `pairId` as the
contact request, so security rules can read the contact status from a
conversation ID; the parent `conversations/{pairId}` document isn't
written yet).
