# Оформление биографий ветеранов

Включить выравнивание по ширине и красную строку в два размера шрифта только в карточке ветерана. Сохранить исходные строки, диапазоны ссылок, пустые строки и интервал между блоками. Историю кладбища и данные Firebase не менять.

## Реализация

- В Android использовать TextAlign.Justify и TextIndent в Compose с прежним ограничением в восемь строк.
- В iOS использовать UITextView с NSParagraphStyle, масштабируемым шрифтом, переходами по ссылкам внутри приложения и ограничением в шесть строк.

## Проверка

- Android — ./gradlew testDebugUnitTest detektAll assembleDebug
- iOS — xcodebuild -workspace OurMemory.xcworkspace -scheme OurMemory -destination 'platform=iOS Simulator,name=iPhone Duo' build test
- Проверить одиночные и двойные переносы, автоматический перенос, ссылки, сворачивание и раскрытие, обе темы, крупный шрифт, четыре языка и неизменность экрана истории.
