# 01. Search should distinguish names in non-Latin scripts

Status: resolved in host checks; native verification pending

## Journey and cause

Home opens its offline Search overlay. An on-screen key or hardware key
updates the local query; the phone can submit Unicode through the existing
opt-in session. The overlay queries `AppSearch.Index` and restores focus by
package identity. `AppSearch.fold` strips all Unicode marks after canonical
decomposition, including meaningful Tamil and Devanagari vowel signs.
`SearchKeys.types` also checks UTF-16 length, not whether a key is one
Unicode character, and rejects supplementary-plane letters from hardware input.

## Change and acceptance

Strip combining accents in the common accent blocks, not all Unicode marks.
Keep canonical equivalence, existing accent-insensitive search for Café,
ranking tiers, offline behavior and focus ownership. Accept one valid
Unicode code point for local typing without splitting a surrogate pair or
exceeding the existing limit. Keep the companion wire format and limits.

Tests must distinguish Tamil and Devanagari label pairs, find a canonically
equivalent spelling, and preserve the established Latin-accent behavior.
Test a supplementary letter, the capacity boundary and an unpaired
surrogate. Later, run the native Search flow on a TV with a keyboard and a
phone input source before claiming accessibility or compatibility coverage.
