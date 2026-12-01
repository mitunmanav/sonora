# 29. Translations
Status: needs-triage
Type: task
Spec: [remaining product backlog](../spec.md), E2.5

## Remaining result

Extract user-facing strings to resources, then add selected languages. Keep
string extraction and each language independently reviewable/revertable.

## Decisions and checks

Owner chooses languages and translation review. Inspect labels in `app`,
`files-core` and `files` without changing stable route/owner identities. Preserve
placeholders, plurals, spoken labels, scene credits and file/server protocols.
Verify fallback English, long text, RTL/focus geometry, both appearances and API
23. Removing one translation must fall back to English without changing settings.
