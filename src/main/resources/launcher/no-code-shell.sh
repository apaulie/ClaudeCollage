#!/usr/bin/env bash
# No-code guard from ClaudeCollage, run by Claude Code before every shell command.
#
# The project guide may run only one plain command at a time, and only from the list below:
# commands that read (git status, ls, cat) and commands that build or test (mvn test, pytest).
# Anything else is blocked, including pipes, redirects and chained commands, so the guide
# can't write a file through the shell. You can still run anything yourself.
#
# Exit code 2 tells Claude Code to block the command and show the guide the reason.

set -u

input=$(cat)

block() {
    echo "Blocked by the no-code guard: $1 If AP wants it run, he runs it himself." >&2
    exit 2
}

if ! command -v jq > /dev/null 2>&1; then
    block "jq isn't installed, so the guard can't read the command (install it with your package manager)."
fi

command_text=$(jq -r '.tool_input.command // empty' <<< "$input") || block "the guard couldn't read the command."

if [ -z "$command_text" ]; then
    block "the command was empty."
fi

# One plain command: no pipes, redirects, chaining, subshells, variables or line breaks.
newline=$'\n'
case "$command_text" in
    *"$newline"* | *";"* | *"&"* | *"|"* | *">"* | *"<"* | *'`'* | *'$'* | *"("* | *")"*)
        block "only one plain command at a time, with no pipes, redirects, chaining or variables."
        ;;
esac

read -r -a words <<< "$command_text"
program="${words[0]}"
first_argument="${words[1]:-}"
rest="${words[*]:1}"

# Secrets stay unread, so they never end up in the conversation.
for word in "${words[@]}"; do
    case "$word" in
        *.env | *.env.* | *.tfvars | *.tfstate | *id_rsa* | *id_ed25519* | *secrets.yaml)
            block "files that can hold secrets stay unread."
            ;;
    esac
done

# Flags that make a reading command write a file or run another program.
for word in "${words[@]}"; do
    case "$word" in
        --output* | -exec | -execdir | -delete | -ok | -okdir | -fprint* | -fls | --fix | --write | -out | -out=* | --ext-diff | --pre | --pre=* | --vacuum* | --rotate)
            block "'$word' would change files or run something else."
            ;;
    esac
done

allow() {
    exit 0
}

# Version checks for any tool: "java -version", "node --version".
if [ "${#words[@]}" -eq 2 ]; then
    case "$first_argument" in
        --version | -version | -v | -V) allow ;;
    esac
fi

case "$program" in
    pwd | ls | cat | head | tail | wc | grep | rg | file | stat | du | df | which | find | free | uptime | whoami)
        allow
        ;;
    shellcheck)
        allow
        ;;
    git)
        case "$first_argument" in
            status | diff | log | show | blame | shortlog | describe) allow ;;
            branch)
                case "$rest" in
                    branch | "branch -a" | "branch -v" | "branch -vv" | "branch --list"* | "branch --show-current") allow ;;
                esac
                ;;
            remote)
                [ "$rest" = "remote -v" ] && allow
                ;;
            stash)
                [ "$rest" = "stash list" ] && allow
                ;;
        esac
        ;;
    mvn | ./mvnw)
        # Every goal has to be one that builds or checks, never one that changes the source.
        for word in "${words[@]:1}"; do
            case "$word" in
                -*) ;;
                clean | compile | test-compile | test | verify | package | spotless:check | checkstyle:check | dependency:tree) ;;
                *) block "'$word' isn't a build or test goal the guide may run." ;;
            esac
        done
        allow
        ;;
    pytest | mypy)
        allow
        ;;
    python | python3)
        [ "$first_argument" = "-m" ] && [ "${words[2]:-}" = "pytest" ] && allow
        ;;
    ruff)
        [ "$first_argument" = "check" ] && allow
        ;;
    npm)
        case "$rest" in
            test | "run test"* | "run lint" | "run build" | "run typecheck" | ls) allow ;;
        esac
        ;;
    npx)
        case "$rest" in
            "tsc --noEmit"* | "vitest run"* | "eslint ."*) allow ;;
        esac
        ;;
    dotnet)
        case "$first_argument" in
            build | test) allow ;;
        esac
        ;;
    docker)
        case "$rest" in
            ps* | images* | "logs "* | "inspect "* | "compose ps"* | "compose logs"* | "compose config"*) allow ;;
        esac
        ;;
    kubectl)
        case "$first_argument" in
            get | describe | logs | top) allow ;;
        esac
        ;;
    terraform)
        case "$rest" in
            validate* | "fmt -check"* | plan*) allow ;;
        esac
        ;;
    systemctl)
        case "$first_argument" in
            status | list-timers | list-units | is-active | is-failed) allow ;;
        esac
        ;;
    journalctl)
        allow
        ;;
esac

block "'$program' isn't on the guide's list of read-only and test commands."
