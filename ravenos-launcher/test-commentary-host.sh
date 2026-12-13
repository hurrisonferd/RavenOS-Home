#!/usr/bin/env bash
# Host-only acceptance. No Android SDK, credentials, model, or external network required.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="$HERE/iappyx-overlay/src/launcher/app/src/main/java/com/iappyx/launcher/ravenos"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
bash "$HERE/test-phone-scene-freshness.sh"
kotlinc "$SRC/RavenCommentaryWorker.kt" "$HERE/tests/RavenCommentaryWorkerTest.kt" -include-runtime -d "$WORK/worker.jar"
java -jar "$WORK/worker.jar"
kotlinc "$SRC/RavenCommentaryProvider.kt" "$SRC/RavenCommentaryContext.kt" "$HERE/tests/RavenCommentaryProviderTest.kt" -include-runtime -d "$WORK/provider.jar"
java -jar "$WORK/provider.jar"
kotlinc "$SRC/RavenCommentaryProvider.kt" "$SRC/RavenCommentaryContext.kt" "$SRC/RavenIntelligenceProvider.kt" "$SRC/RavenLocalCommentary.kt" "$HERE/tests/RavenLocalCommentaryTest.kt" -include-runtime -d "$WORK/local.jar"
java -jar "$WORK/local.jar"
kotlinc "$SRC/RavenLocalChatSession.kt" "$SRC/RavenIntelligenceProvider.kt" "$SRC/RavenCommentaryContext.kt" "$HERE/tests/RavenLocalChatSessionTest.kt" -include-runtime -d "$WORK/chat.jar"
java -jar "$WORK/chat.jar"
kotlinc "$SRC/RavenVoiceTurnGate.kt" "$SRC/RavenLocalChatSession.kt" "$SRC/RavenIntelligenceProvider.kt" "$SRC/RavenCommentaryContext.kt" "$HERE/tests/RavenVoiceTurnGateTest.kt" -include-runtime -d "$WORK/voice.jar"
java -jar "$WORK/voice.jar"
bash "$HERE/tests/test-upgrade-identity.sh"
kotlinc "$SRC/RavenResidentPortraits.kt" "$HERE/tests/RavenResidentPortraitsTest.kt" -include-runtime -d "$WORK/portraits.jar"
java -jar "$WORK/portraits.jar" "$HERE/iappyx-overlay/src/launcher/app/src/main/assets/ravenos/faeryware/portraits/portrait-index.tsv" "$@"
kotlinc "$SRC/RavenOrbPresentation.kt" "$HERE/tests/TestRavenOrbPresentation.kt" -include-runtime -d "$WORK/orb-presentation.jar"
java -jar "$WORK/orb-presentation.jar"
printf '%s\n' 'HOST SUITE COMPLETE; native Android, JSON codec, real model and device acceptance NOT TESTED.'
