#!/usr/bin/env bash
#
# Fails if anything credential-shaped has been committed (in the working tree or anywhere in
# history), or if a file that must never be tracked has been.
#
# Deliberately not a hosted scanning action. Those either need a licence key on an organisation
# repository or upload a report off-platform. The patterns are matched here, where they can be
# read, audited and run locally against the same history CI sees.
#
# Two tiers, so the scan can be extended without crying wolf:
#  - STRONG: provider-shaped strings (Google/Gemini, GitHub, Anthropic, OpenAI, Slack, AWS,
#    OAuth/JWT/bearer tokens, private keys). These are never suppressed as placeholders.
#  - GENERIC: api-key/password/token assignments whose value is a quoted literal or an
#    env-style KEY=value and contains a digit. The digit and quoting requirements keep
#    ordinary code (apiKey = configuration.apiKey) and word-like test fixtures from
#    matching, and lines naming a known placeholder/fake value are skipped for this tier.
#
# Usage:  scripts/scan-secrets.sh            (from the root of a git checkout)
# Exit:   0 = clean, 1 = something was found, or the scan itself could not run.

set -uo pipefail

STRONG_PATTERNS='AIza[0-9A-Za-z_-]{35}|gh[pousr]_[0-9A-Za-z]{36,255}|github_pat_[0-9A-Za-z_]{20,255}|-----BEGIN [A-Z ]*PRIVATE KEY-----|xox[baprs]-[0-9A-Za-z-]{10,}|AKIA[0-9A-Z]{16}|(^|[^A-Za-z0-9_-])(sk-ant-[0-9A-Za-z_-]{20,}|sk-proj-[0-9A-Za-z_-]{20,}|sk-[0-9A-Za-z]{32,})|ya29\.[0-9A-Za-z_-]{20,}|eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}|[Bb]earer[[:space:]]([A-Za-z0-9._-]{15,}[0-9][A-Za-z0-9._-]*|[A-Za-z0-9._-]*[0-9][A-Za-z0-9._-]{15,})'
GENERIC_PATTERNS="(api[_-]?key|apikey|secret[_-]?key|access[_-]?token|auth[_-]?token|store[_-]?password|key[_-]?password|password|passwd)[[:space:]]*[:=][[:space:]]*[\"']([A-Za-z0-9._~+/=-]{9,}[0-9][A-Za-z0-9._~+/=-]*|[0-9][A-Za-z0-9._~+/=-]{9,})[\"']|[A-Za-z0-9_.-]*(api[_-]?key|secret|password|passwd|token)[A-Za-z0-9_-]*=([^[:space:]\"',;]{7,}[0-9][^[:space:]\"',;]*|[0-9][^[:space:]\"',;]{7,})"
# AiHttpTest exercises credential-shaped strings to prove they are redacted, so its
# fake values are exempt from the GENERIC tier only; STRONG patterns still scan it.
ALLOW_PATHS='^scripts/scan-secrets\.sh$|^app/src/test/java/com/example/AiHttpTest\.kt$'
PLACEHOLDER_RE='YOUR_|MY_GEMINI_API_KEY|EXAMPLE|PLACEHOLDER|CHANGEME|CHANGE_ME|REDACTED|FAKE|DUMMY|SHOULD_NOT|XXXX'

hits=$(mktemp)
untracked=$(mktemp)
history_log=$(mktemp)
history_map=$(mktemp)
trap 'rm -f "$hits" "$untracked" "$history_log" "$history_map"' EXIT

failed=0

is_allowed_path() {
    printf '%s' "$1" | grep -Eq "$ALLOW_PATHS"
}

is_placeholder_line() {
    printf '%s' "$1" | grep -Eiq "$PLACEHOLDER_RE"
}

# Report each hit in the current hits file. The loop reads a redirected file in the
# main shell (not a pipeline), so failed=1 survives.
process_worktree_hits() {
    local tier=$1
    local hit file content
    while IFS= read -r hit; do
        [ -z "$hit" ] && continue
        file=${hit%%:*}
        content=${hit#*:}
        if [ "$tier" = generic ] && is_allowed_path "$file"; then
            continue
        fi
        if [ "$tier" = generic ] && is_placeholder_line "$content"; then
            continue
        fi
        printf '::error file=%s::Possible committed secret on this line.\n' "$file"
        failed=1
    done <"$hits"
}

scan_tracked() {
    local tier=$1 patterns=$2
    local status
    if [ "$tier" = generic ]; then
        git grep -nI -i -E "$patterns" -- . >"$hits" 2>/dev/null; status=$?
    else
        git grep -nI -E "$patterns" -- . >"$hits" 2>/dev/null; status=$?
    fi
    if [ "$status" -gt 1 ]; then
        printf '::error::Working-tree scan failed to run (git grep exit %s).\n' "$status"
        failed=1
        return
    fi
    if [ "$status" -eq 0 ]; then
        process_worktree_hits "$tier"
    fi
}

scan_untracked() {
    local tier=$1 patterns=$2
    local status file grep_status
    git ls-files --others --exclude-standard >"$untracked" 2>/dev/null; status=$?
    if [ "$status" -ne 0 ]; then
        printf '::error::Could not list untracked files (git ls-files exit %s).\n' "$status"
        failed=1
        return
    fi
    : >"$hits"
    # -H forces the filename prefix: grep omits it for a single-file operand.
    while IFS= read -r file; do
        [ -f "$file" ] || continue
        if [ "$tier" = generic ]; then
            grep -HnI -i -E "$patterns" -- "$file" >>"$hits" 2>/dev/null; grep_status=$?
        else
            grep -HnI -E "$patterns" -- "$file" >>"$hits" 2>/dev/null; grep_status=$?
        fi
        if [ "$grep_status" -gt 1 ]; then
            printf '::error file=%s::Could not scan this untracked file.\n' "$file"
            failed=1
        fi
    done <"$untracked"
    process_worktree_hits "$tier"
}

process_history_hits() {
    local tier=$1
    local hit lineno content file
    while IFS= read -r hit; do
        [ -z "$hit" ] && continue
        lineno=${hit%%:*}
        content=${hit#*:}
        case "$lineno" in
            ''|*[!0-9]*) continue ;;
        esac
        # Attribute the hit to the file whose diff chunk contains it, via the map of
        # chunk-start line numbers built once below.
        file=$(awk -v n="$lineno" 'BEGIN{FS="\t"} $1<=n{f=$2} END{print f}' "$history_map")
        if [ "$tier" = generic ] && [ -n "$file" ] && is_allowed_path "$file"; then
            continue
        fi
        if [ "$tier" = generic ] && is_placeholder_line "$content"; then
            continue
        fi
        printf '::error::Credential-shaped string in the commit history (not just the tip).\n'
        failed=1
    done <"$hits"
}

scan_history_tier() {
    local tier=$1 patterns=$2
    local status
    if [ "$tier" = generic ]; then
        grep -nE -i "$patterns" "$history_log" >"$hits" 2>/dev/null; status=$?
    else
        grep -nE "$patterns" "$history_log" >"$hits" 2>/dev/null; status=$?
    fi
    if [ "$status" -gt 1 ]; then
        printf '::error::History scan failed to run (grep exit %s).\n' "$status"
        failed=1
        return
    fi
    if [ "$status" -eq 0 ]; then
        process_history_hits "$tier"
    fi
}

# Tracked working-tree files first: the common case of a secret about to be committed.
scan_tracked strong "$STRONG_PATTERNS"
scan_tracked generic "$GENERIC_PATTERNS"

# Then untracked (not ignored) files, so a new secret file that was never added is still
# caught by a local run. git grep above only sees tracked files.
scan_untracked strong "$STRONG_PATTERNS"
scan_untracked generic "$GENERIC_PATTERNS"

# Then every commit in the history, so a key that was added and removed is still caught.
# The removal is the point: it looks like the leak has been dealt with, and it has not.
# Results go to a temp file and are read back in the main shell. The previous version
# piped git log into a while loop, whose failed=1 died in the pipeline subshell (and a
# trailing || true hid grep failures), so this check could never fail CI.
git log --all -p --no-color -U0 -- . >"$history_log" 2>/dev/null; status=$?
if [ "$status" -ne 0 ]; then
    printf '::error::Could not read commit history (git log exit %s); refusing to pass an unscanned tree.\n' "$status"
    failed=1
else
    # One pass over the log recording where each file chunk starts, so attributing a hit
    # is a lookup in a small map instead of a head scan of the whole log per hit.
    awk '/^\+\+\+ b\// {print NR"\t"substr($0,7)}' "$history_log" >"$history_map"; status=$?
    if [ "$status" -ne 0 ]; then
        printf '::error::Could not index commit history by file (awk exit %s).\n' "$status"
        failed=1
    fi
    scan_history_tier strong "$STRONG_PATTERNS"
    scan_history_tier generic "$GENERIC_PATTERNS"
fi

# Files that must never be tracked, whatever they contain.
for forbidden in .env local.properties; do
    if git ls-files --error-unmatch "$forbidden" >/dev/null 2>&1; then
        printf '::error::%s is tracked and must never be committed.\n' "$forbidden"
        failed=1
    fi
done

for glob in '*.jks' '*.keystore' '*.p12' '*.pem' '*.pfx' '*.pepk' '*.base64'; do
    # git ls-files takes globs literally, so expand in the shell and match the results.
    matched=$(git ls-files | grep -E "${glob//./\\.}$" || true)
    if [ -n "$matched" ]; then
        printf '::error::A key or certificate (%s) is tracked: %s\n' "$glob" "$matched"
        failed=1
    fi
done

# Env-file variants (.env.local, sub/env.production, ...). .env.example is the documented
# placeholder file and is the only env-shaped name allowed to be tracked.
matched=$(git ls-files | grep -E '(^|/)\.env(\..+)?$' | grep -vE '(^|/)\.env\.example$' || true)
if [ -n "$matched" ]; then
    printf '::error::An env file that must never be tracked is tracked: %s\n' "$matched"
    failed=1
fi

if [ "$failed" -ne 0 ]; then
    echo
    echo "A credential-shaped string or a forbidden file is present."
    echo "Remove it, then rotate the key - removing it from the repository is not enough once it"
    echo "has been committed."
    exit 1
fi

echo "No secrets found."
