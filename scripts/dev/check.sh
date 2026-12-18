#!/usr/bin/env bash
# Non-integration checks with a compact result. Full Gradle output goes to build/agent-logs/<name>.log.
#
# Usage:
#   scripts/dev/check.sh lint                         # ktlintCheck, all modules
#   scripts/dev/check.sh static                       # ktlintCheck detekt checkstyleMain spotbugsMain (as in CI)
#   scripts/dev/check.sh static compile               # lint/static/compile/format can be combined in one run
#   scripts/dev/check.sh compile                      # main + test + integrationTest sources, all modules (compile only)
#   scripts/dev/check.sh unit                         # all unit tests
#   scripts/dev/check.sh unit <module> [--tests X]    # e.g. :pubnub-kotlin:pubnub-kotlin-impl --tests "com.pubnub.foo.BarTest"
#   scripts/dev/check.sh unit-ios [<module>] [--tests X]   # iosSimulatorArm64Test (macOS + Xcode + CocoaPods; PubNubSwift is fetched from Git)
#   scripts/dev/check.sh unit-js|unit-jvm [<module>] [--tests X]   # KMP jsTest / jvmTest (pass --tests: commonTest has live-network classes)
#   scripts/dev/check.sh yarn-lock                    # kotlinUpgradeYarnLock (WRITES kotlin-js-store/yarn.lock)
#   scripts/dev/check.sh format                       # ktlintFormat (WRITES files; run on request only)
#
# Running integration tests is intentionally NOT here (compile only compiles them); see integration-kotlin.sh /
# integration-gson.sh, and docs-snippets.sh for the live docs samples.
set -uo pipefail
source "$(dirname "${BASH_SOURCE[0]}")/_lib.sh"

if [ "${1:-}" = "unit" ]; then
  shift
  if [ $# -eq 0 ]; then
    run_gradle unit . test
  else
    module="$1"; shift
    run_gradle unit . "$module:test" "$@"
  fi
  exit $?
fi

case "${1:-}" in
  unit-ios|unit-js|unit-jvm)
    name="$1"; shift
    case "$name" in
      unit-ios) task=iosSimulatorArm64Test ;;
      unit-js)  task=jsNodeTest ;;  # the aggregate jsTest does not accept --tests
      unit-jvm) task=jvmTest ;;
    esac
    # A module is recognized by a leading ':'; anything else (e.g. --tests X) is passed through as a Gradle argument.
    if [ $# -gt 0 ] && [ "${1#:}" != "$1" ]; then
      module="$1"; shift
      run_gradle "$name" . "$module:$task" "$@"
    else
      run_gradle "$name" . "$task" "$@"
    fi
    exit $?
    ;;
  yarn-lock)
    # Regenerates kotlin-js-store/yarn.lock after an npm dependency bump (WRITES the lock file).
    run_gradle yarn-lock . kotlinUpgradeYarnLock
    exit $?
    ;;
esac

# lint / static / compile / format can be combined in one Gradle run, e.g. `check.sh static compile`.
tasks=()
name=""
for word in "$@"; do
  case "$word" in
    lint)    tasks+=(ktlintCheck) ;;
    static)  tasks+=(ktlintCheck detekt checkstyleMain spotbugsMain) ;;  # same set as CI run-validations.yml
    compile) tasks+=(compileKotlin compileKotlinJvm compileJava compileTestKotlin compileTestKotlinJvm compileTestJava compileIntegrationTestKotlin compileIntegrationTestJava) ;;
    format)  tasks+=(ktlintFormat) ;;
    *) sed -n '2,17p' "$0"; exit 64 ;;
  esac
  name="${name:+$name+}$word"
done
[ ${#tasks[@]} -eq 0 ] && { sed -n '2,17p' "$0"; exit 64; }

run_gradle "$name" . "${tasks[@]}"
