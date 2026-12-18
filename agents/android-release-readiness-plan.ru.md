# Завершение Android-аудита перед выпуском

Исходный main совпадает с origin/main на c7f2156. Кандидат правил взят из ~/.local/share/ourmemory-web/rules-MnxEKR. Проверки записи выполняются в demo-ourmemory. Web и iOS используются для анализа совместимости.

## A-19. Восстановление заявки

После остановки процесса форма и контрольные точки загрузки теряются. Хранить черновик, проверенные фото и состояние отправки локально вне резервных копий. Сохранять ID заявки и пути фото до записи, возобновлять по сессии Storage, подтверждать финальную запись серверным запросом с фильтром по автору. Протокол очереди очистки описать без реализации, поскольку посетителю доступно лишь создание файлов.

```kotlin
val task = reference.putFile(photo.localUri, metadata, photo.uploadSessionUri)
task.await()
journal.markUploaded(photo.index)
```

## A-04, A-05 и CP-04. Конкурентные записи

Закрытый экран сейчас скрывает результат повтора модерации. Восстанавливать снимок операции и сверять UUID с серверной квитанцией. Независимые поля сливать с актуальной версией. Дописанные модератором материалы сохранять при редактировании исходной части списка. Неоднозначные изменения оставлять в черновике.

```kotlin
val receipt = mapOf("reviewerUid" to uid, "operationId" to operationId)
root.updateChildren(decisionUpdates + (receiptPath to receipt) + (versionPath to nextVersion)).await()
```

## A-18. Прогресс

Web удаляет неизвестный stopId при обычном сохранении остановок. Не вводить общий формат до поддержки всеми редакторами. Сохранить исходные отметки, показывать соответствия перед переносом. Для повторяющихся захоронений учитывать исходный снимок маршрута и оставлять неоднозначные отметки в архиве.

```kotlin
dataStore.edit { preferences ->
    preferences[backupKey] = preferences[backupKey] ?: previousMarks
    preferences[progressKey] = preferences[progressKey].orEmpty() + confirmedMarks
    preferences[confirmationKey] = true
}
```

## CP-06 и верификация

Release использует Play Integrity, локальный вариант изолирован от рабочей Firebase.

```kotlin
if (BuildConfig.USE_FIREBASE_EMULATORS) {
    check(FirebaseApp.getInstance().options.projectId == "demo-ourmemory")
}
```

Проверить два UID, оба порядка конкурентных записей, отзыв роли, потерю ответа и возобновление после завершения процесса. Сверить объекты и записи при обрыве на втором фото и перед RTDB. Проверить перестановку, удаление, повторное захоронение, отсутствующие координаты и архив. Проверить карту, геолокацию и QR на локальном устройстве, OAuth, Play Integrity и AI при наличии разрешённой среды.

```bash
./gradlew detektAll testDebugUnitTest testReleaseUnitTest lintDebug lintRelease
./gradlew connectedEmulatorAndroidTest
./gradlew assembleDebug assembleRelease bundleRelease
```

Сверить подписи, SHA-256, mapping и неизменность baseline. Обновить отчёт. После проверок отправить Android-коммит в origin/main обычным push и сверить полный SHA.
