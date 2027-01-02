#!/usr/bin/env bash
# Одноразовое завершение именно этой очереди после выхода оркестратора.
set -euo pipefail

fail() {
    printf '%s\n' "$*" >&2
    exit 1
}

root=$(git rev-parse --show-toplevel)
cd -- "$root"
[[ $(git branch --show-current) == main ]] || fail 'Для закрытия очереди нужна ветка main.'
common=$(git rev-parse --path-format=absolute --git-common-dir)
exec 9>"$common/universal-orchestrator.lock"
flock -n 9 || fail 'Оркестратор ещё работает. Очередь и журнал сохранены.'
[[ ! -e orchestrator/.runtime/checkpoint.json ]] || fail 'Осталась контрольная точка оркестратора.'
[[ -z $(git status --porcelain) ]] || fail 'Закрытие требует чистого рабочего дерева.'

plan=$(bash orchestrator/run.sh --list)
completed=$(awk -F ' [|] ' 'NR > 1 {print $1, $3}' <<< "$plan")
expected=$'LIFE-02B done\nINFO-01 done\nINFO-02 done\nCLEAN-01 done'
[[ $completed == "$expected" ]] || fail 'Состав очереди изменился или есть незавершённые задачи.'
for reference in life-calendar-spec.md information-screens-spec.md life-calendar-light-80.png life-calendar-dark-75.png about.png time-exchange.png; do
    [[ ! -e docs/design/$reference ]] || fail "В папке макетов остался файл $reference."
done

printf '# Рабочая очередь\n' > orchestrator/TASKS.md
: > orchestrator/PROGRESS.md
rm -- tools/finish-information-screens.sh
git add -- orchestrator/TASKS.md orchestrator/PROGRESS.md tools/finish-information-screens.sh
git diff --cached --check
git commit -m 'chore(orchestrator): clear the completed information screens queue'
git push origin HEAD:refs/heads/main
