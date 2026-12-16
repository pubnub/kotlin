#!/usr/bin/env bash
#
# create-classes.sh — register the custom JvmTest* DataSync classes the integration
# test suites expect to find on the keyset. The keyset is shared with other SDKs, so every
# class name carries CLASS_PREFIX (shared.sh) to mark it as this repo's (Java + Kotlin).
#
# There is no SDK method to create classes — the SDK only creates *instances*
# (entities, relationships, memberships) that reference a class by name. The classes
# themselves must exist on the keyset beforehand; this script provisions them.
#
# A 409 on POST means the class version already exists — run delete-classes.sh first
# if you need to change a schema, then re-run this.
#
# NEVER touches User/Channel (built-in Global classes) or Membership (not a class here). It only
# registers SubKey subclasses that extend them (JvmTestSubUser, JvmTestSubChannel).
#
# Usage:
#   SDK_DS_API_KEY=... SDK_DS_SUB_KEY=... ./create-classes.sh

set -euo pipefail

. "$(dirname "${BASH_SOURCE[0]}")/shared.sh"

require_environment

NODE="${CLASS_PREFIX}TestNode"
USER_CLASS="${CLASS_PREFIX}TestUser"
SUB_USER="${CLASS_PREFIX}TestSubUser"
SUB_CHANNEL="${CLASS_PREFIX}TestSubChannel"
FRIENDSHIP="${CLASS_PREFIX}TestFriendship"
OWNERSHIP="${CLASS_PREFIX}TestOwnership"

# How long an entity/relationship of these classes lives before the server expires it.
TTL_SEC=259200 # 3 days

# JvmTestNode — generic entity used for BOTH sides of every relationship. No custom props.
say "entity-class: $NODE v1 (generic node, no custom props)"
meta_post "$META/entity-classes/$NODE/versions/1" "$ENTITY_CLASS_MT" "$(cat <<JSON
{
  "data": {
    "description": "IT generic node entity class",
    "config": { "ttlSec": $TTL_SEC }
  }
}
JSON
)"

# JvmTestUser — username=full (covers filter + filterFast + sort), email/status/signupDate=simple.
# Projections: email is admin-only (the discriminating field); the rest are in __default__ + admin.
say "entity-class: $USER_CLASS v1 (username full; email/status/signupDate simple; email admin-only projection)"
meta_post "$META/entity-classes/$USER_CLASS/versions/1" "$ENTITY_CLASS_MT" "$(cat <<JSON
{
  "data": {
    "description": "IT user entity class",
    "config": { "ttlSec": $TTL_SEC },
    "properties": [
      { "name": "username",   "path": "/payload/username",   "valueKind": "string", "filtering": "full",   "isNullable": false, "projections": [{ "name": "__default__" }, { "name": "admin" }] },
      { "name": "email",      "path": "/payload/email",      "valueKind": "string", "filtering": "simple", "isNullable": true,  "projections": [{ "name": "admin" }] },
      { "name": "status",     "path": "/status",             "valueKind": "string", "filtering": "simple", "isNullable": true,  "projections": [{ "name": "__default__" }, { "name": "admin" }] },
      { "name": "signupDate", "path": "/payload/signupDate", "valueKind": "date",   "filtering": "simple", "isNullable": true,  "projections": [{ "name": "__default__" }, { "name": "admin" }] }
    ]
  }
}
JSON
)"

# JvmTestSubUser — SubKey subclass of the built-in Global User v1. Inherits User's `name`/`type` (full) and adds
# `email` (simple), which is only filterable/sortable when getUsers is scoped to className = JvmTestSubUser.
say "entity-class: $SUB_USER v1 (extends User v1; email simple)"
meta_post "$META/entity-classes/$SUB_USER/versions/1" "$ENTITY_CLASS_MT" "$(cat <<JSON
{
  "data": {
    "description": "IT User subclass",
    "extends": { "name": "User", "version": 1 },
    "config": { "ttlSec": $TTL_SEC },
    "properties": [
      { "name": "email", "path": "/payload/email", "valueKind": "string", "filtering": "simple", "isNullable": true, "projections": [{ "name": "__default__" }] }
    ]
  }
}
JSON
)"

# JvmTestSubChannel — SubKey subclass of the built-in Global Channel v1. Inherits Channel's `name`/`type` (full) and
# adds `topic` (simple), which is only filterable/sortable when getChannels is scoped to className = JvmTestSubChannel.
say "entity-class: $SUB_CHANNEL v1 (extends Channel v1; topic simple)"
meta_post "$META/entity-classes/$SUB_CHANNEL/versions/1" "$ENTITY_CLASS_MT" "$(cat <<JSON
{
  "data": {
    "description": "IT Channel subclass",
    "extends": { "name": "Channel", "version": 1 },
    "config": { "ttlSec": $TTL_SEC },
    "properties": [
      { "name": "topic", "path": "/payload/topic", "valueKind": "string", "filtering": "simple", "isNullable": true, "projections": [{ "name": "__default__" }] }
    ]
  }
}
JSON
)"

# JvmTestFriendship — MANY_TO_MANY, both sides JvmTestNode. status=full covers relationship filter/sort.
# secret=admin-only projection (the discriminating field) — mirrors JvmTestUser.email; exercises the
# relationship projection read + DS-0202 write-guard.
say "relationship-class: $FRIENDSHIP v1 (many-to-many, $NODE<->$NODE, status full; secret admin-only projection)"
meta_post "$META/relationship-classes/$FRIENDSHIP/versions/1" "$RELATIONSHIP_CLASS_MT" "$(cat <<JSON
{
  "data": {
    "cardinality": "many-to-many",
    "entityAClass": "$NODE",
    "entityBClass": "$NODE",
    "properties": [
      { "name": "status", "path": "/status",         "valueKind": "string", "filtering": "full",   "isNullable": true },
      { "name": "secret", "path": "/payload/secret", "valueKind": "string", "filtering": "simple", "isNullable": true, "projections": [{ "name": "admin" }] }
    ]
  }
}
JSON
)"

# JvmTestOwnership — ONE_TO_ONE, both sides JvmTestNode. Only exists to make DS-0801 (cardinality 409) reachable.
say "relationship-class: $OWNERSHIP v1 (one-to-one, $NODE<->$NODE)"
meta_post "$META/relationship-classes/$OWNERSHIP/versions/1" "$RELATIONSHIP_CLASS_MT" "$(cat <<JSON
{
  "data": {
    "cardinality": "one-to-one",
    "entityAClass": "$NODE",
    "entityBClass": "$NODE"
  }
}
JSON
)"

finish
