# Live docs snippet tests (Java)

The Java twins of the live docs snippet tests. The shared support code (keys, clients, waits, janitor, tools) and the
full README are in the Kotlin module:
[`pubnub-kotlin/pubnub-kotlin-impl/src/integrationTest/kotlin/com/pubnub/docs/README.md`](../../../../../../../../pubnub-kotlin/pubnub-kotlin-impl/src/integrationTest/kotlin/com/pubnub/docs/README.md).

## Keys

There is no env file in this folder. Kotlin and Java tests share one env file, in the Kotlin tier folder:

1. Copy `pubnub-kotlin/pubnub-kotlin-impl/src/integrationTest/kotlin/com/pubnub/docs/.env.example` to `.env.local`
   in the same folder (git-ignored), or point `LIVE_ENV_FILE` at another file.
2. Fill in the `JAVA_*` names (`JAVA_PUBLISH_KEY`, `JAVA_PAM_SECRET_KEY`, `JAVA_DS_SECRET_KEY`, ...). The Java tests
   have their own keysets and read only these names. The plain names are for the Kotlin tests.

Real environment variables with the same names win over the file.

The Java tests pick the `JAVA_*` names on their own, from Gradle and from IntelliJ. `-Ddocs.sdk=kotlin|java` overrides
the choice.

## Run

```bash
scripts/dev/docs-snippets.sh lint                     # compile and offline checks, no keys
scripts/dev/docs-snippets.sh run [group] --sdk java   # live tests of the Java tree
```
