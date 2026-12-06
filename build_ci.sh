#!/bin/bash
echo "🚀 Запуск автосборки NEXUS OS..."

if [ ! -d ".git" ]; then
    git init
    git branch -M main
fi

git add .
git commit -m "Auto-build by NEXUS OS: $(date +'%Y-%m-%d %H:%M')" || echo "Нет изменений для коммита."

if ! gh repo view > /dev/null 2>&1; then
    echo "Создаю репозиторий на GitHub..."
    gh repo create nexus_core_android --public --source=. --remote=origin --push
else
    git push -u origin main
fi

sleep 5
RUN_ID=$(gh run list --limit 1 --json databaseId --jq '.[0].databaseId')

if [ -z "$RUN_ID" ]; then
    echo "❌ Ошибка: Не удалось найти запущенную сборку."
    exit 1
fi

echo "⏳ Сборка запущена (ID: $RUN_ID). Ждем завершения..."
gh run watch $RUN_ID

STATUS=$(gh run view $RUN_ID --json conclusion --jq '.conclusion')

if [ "$STATUS" = "success" ]; then
    echo "✅ Сборка успешна! Скачиваю APK..."
    gh run download $RUN_ID -n app-debug
    echo "📦 Устанавливаю на планшет..."
    adb install -r app-debug/app-debug.apk
    echo "🎉 Готово! Приложение установлено."
else
    echo "❌ Сборка упала с ошибкой. Получаю логи..."
    gh run view $RUN_ID --log-failed
fi
