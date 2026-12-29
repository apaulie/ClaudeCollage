#!/usr/bin/env bash
# No-code guard from ClaudeCollage, run by Claude Code after every reply from the guide.
#
# If the reply has a block of code in it, this writes the reply to .claude/guide-slips.log
# and asks the guide to take it back and help again in plain words. It can't unshow what
# you already saw, but the log keeps an honest record: an empty log means no slips.

set -u

input=$(cat)

if ! command -v jq > /dev/null 2>&1; then
    exit 0
fi

reply=$(jq -r '.last_assistant_message // empty' <<< "$input")
already_asked=$(jq -r '.stop_hook_active // false' <<< "$input")

# Older Claude Code versions don't send the reply itself, so read it from the transcript.
if [ -z "$reply" ]; then
    transcript=$(jq -r '.transcript_path // empty' <<< "$input")
    transcript="${transcript/#\~/$HOME}"

    if [ -n "$transcript" ] && [ -f "$transcript" ]; then
        reply=$(jq -rs '[.[] | select(.type == "assistant")] | last | .message.content[]? | select(.type == "text") | .text' "$transcript" 2> /dev/null)
    fi
fi

if ! grep -qE '^[[:space:]]*(```|~~~)' <<< "$reply"; then
    exit 0
fi

project_folder="${CLAUDE_PROJECT_DIR:-.}"
slip_log="$project_folder/.claude/guide-slips.log"

{
    printf '=== %s: the guide showed a code block\n' "$(date '+%Y-%m-%d %H:%M')"
    printf '%s\n\n' "$reply"
} >> "$slip_log"

# Ask once. If the correction slips too, it is logged and the turn ends.
if [ "$already_asked" = "true" ]; then
    exit 0
fi

jq -n --arg reason "The no-code guard found a code block in your last reply and logged it in .claude/guide-slips.log. Tell AP in one line that you slipped and that he shouldn't copy that code. Then give the same help again in plain words, with no code blocks and no code he could paste." \
    '{decision: "block", reason: $reason}'
