#!/usr/bin/env bash
#
# delete-classes.sh — remove the custom JvmTest* DataSync classes (CLASS_PREFIX in shared.sh) that
# create-classes.sh registers. 404s are expected on a keyset the classes were never registered on.
#
# Deleting a class does NOT delete the entities/relationships registered under it —
# they are simply left orphaned (no instance-driven 409). Bounded to this repo's prefixed
# names only; there is no bulk delete and this must never touch User/Channel/Membership
# or other SDKs' classes on the shared keyset.
# Orphaned instances can no longer be read or removed, so run the ITs' cleanup before deleting a class.
#
# Usage:
#   SDK_DS_API_KEY=... SDK_DS_SUB_KEY=... ./delete-classes.sh

set -euo pipefail

. "$(dirname "${BASH_SOURCE[0]}")/shared.sh"

require_environment

CLASS_PATHS=(
  "entity-classes/${CLASS_PREFIX}TestSubChannel/versions/1"
  "entity-classes/${CLASS_PREFIX}TestSubUser/versions/1"
  "relationship-classes/${CLASS_PREFIX}TestOwnership/versions/1"
  "relationship-classes/${CLASS_PREFIX}TestFriendship/versions/1"
  "entity-classes/${CLASS_PREFIX}TestUser/versions/1"
  "entity-classes/${CLASS_PREFIX}TestNode/versions/1"
)

say "deleting ${#CLASS_PATHS[@]} class versions"

for path in "${CLASS_PATHS[@]}"; do
  meta_delete "$META/$path"
done

finish
