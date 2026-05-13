#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
  cat <<'MSG'
Usage: scripts/commit-local-changes.sh

Runs local verification, stages the current Språk changeset, and commits it.
Requires repo or global git user.name and user.email to be configured first.
MSG
  exit 0
elif [[ -n "${1:-}" ]]; then
  echo "Usage: scripts/commit-local-changes.sh" >&2
  exit 2
fi

if [[ -z "$(git config --get user.name || true)" || -z "$(git config --get user.email || true)" ]]; then
  cat >&2 <<'MSG'
Git identity is not configured for this repository.

Configure it once, then rerun this script, for example:
  git config user.name "Ken"
  git config user.email "ken@example.com"

Use --global instead of repo-local config only if you want the identity shared across repositories.
MSG
  exit 1
fi

git diff --check
bash -n scripts/install-debug-apk.sh scripts/device-test-preflight.sh scripts/verify-local.sh scripts/commit-local-changes.sh
scripts/verify-local.sh

git add README.md \
  app/src/main/java/com/kenpat/sprak/MainActivity.kt \
  app/src/main/java/com/kenpat/sprak/data/model/ConversationModels.kt \
  app/src/main/java/com/kenpat/sprak/domain/ConversationStateMachine.kt \
  app/src/main/java/com/kenpat/sprak/domain/ProcessConversationTurnUseCase.kt \
  app/src/main/java/com/kenpat/sprak/ui/screens/ConversationScreen.kt \
  app/src/main/java/com/kenpat/sprak/ui/screens/ConversationViewModel.kt \
  app/src/main/java/com/kenpat/sprak/ui/screens/settings/SettingsScreen.kt \
  app/src/main/java/com/kenpat/sprak/ui/screens/settings/SettingsViewModel.kt \
  app/src/test/java/com/kenpat/sprak/domain/ProcessConversationTurnUseCaseTest.kt \
  app/src/test/java/com/kenpat/sprak/ui/ConversationViewModelPipelineTest.kt \
  app/src/test/java/com/kenpat/sprak/ui/ConversationViewModelTest.kt \
  app/src/test/java/com/kenpat/sprak/ui/SettingsViewModelTest.kt \
  docs/DEVICE_TEST_PLAN.md \
  docs/IMPLEMENTATION_PLAN.md \
  docs/PHASE1_SPEC.md \
  docs/UNCOMMITTED_CHANGESET.md \
  scripts/README.md \
  scripts/device-test-preflight.sh \
  scripts/install-debug-apk.sh \
  scripts/verify-local.sh \
  scripts/commit-local-changes.sh

git commit -m "Polish conversation UX and transcript export"
