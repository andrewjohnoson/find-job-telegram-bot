(
  set -a
  source ./.env
  set +a
  ./gradlew test --tests '*FindJobTelegramBotApplicationTests'
)