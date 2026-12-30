import 'package:flutter_test/flutter_test.dart';
import 'package:nubo/app.dart';
import 'package:nubo/controllers/nubo_store.dart';
import 'package:nubo/widgets/language_flag.dart';

void main() {
  testWidgets('Nubo auth gate renders cleanly after initialization',
      (WidgetTester tester) async {
    final store = NuboStore();
    store.isInitialized = true;

    await tester.pumpWidget(NuboApp(store: store));
    await tester.pump();

    expect(find.text('Nubo'), findsOneWidget);
    expect(find.text('Continue with Google'), findsOneWidget);

    store.dispose();
  });

  testWidgets('Auth gate language flag shows active locale and toggles',
      (WidgetTester tester) async {
    final store = NuboStore();
    store.isInitialized = true;

    await tester.pumpWidget(NuboApp(store: store));
    await tester.pump();

    expect(
      tester.widget<LanguageFlag>(find.byType(LanguageFlag)).localeCode,
      'en',
    );
    expect(find.text('Continue with Google'), findsOneWidget);

    await tester.tap(find.byType(LanguageFlag));
    await tester.pump();

    expect(store.localeCode, 'es');
    expect(
      tester.widget<LanguageFlag>(find.byType(LanguageFlag)).localeCode,
      'es',
    );
    expect(find.text('Continuar con Google'), findsOneWidget);

    store.dispose();
  });
}
