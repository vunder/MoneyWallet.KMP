# Tiered rate stored as JSON in AdditionalInfo; legacy InterestRate key kept

A Tiered rate is saved as a JSON list of Interest tiers under a new key in `Account.AdditionalInfo`, not in a new table or column. A migration converts every existing `InterestRate` value into a single tier from 0, but it also keeps writing `InterestRate` (set to the first tier's rate), because Accounts sync between devices and older app versions only read that key. Removing it right away would silently zero interest on devices that haven't updated. The legacy key is to be dropped in a later release, once old versions no longer matter.

The first Interest tier must always have lower bound 0, so every non-negative balance falls into some tier; the JSON is invalid without it.

Considered: a dedicated tiers table (needs a Room schema migration and sync changes for little gain), and replacing the key outright (breaks older clients).

Known gap, accepted: an older client that edits only `InterestRate` leaves the tiers JSON stale, and newer clients read the JSON, so that edit is lost. We accept this until older versions are retired rather than guessing intent from a mismatch.
