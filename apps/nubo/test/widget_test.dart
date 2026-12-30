import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:nubo/app.dart';
import 'package:nubo/controllers/nubo_store.dart';
import 'package:nubo/widgets/language_flag.dart';
import 'package:nubo/widgets/nubo_wordmark.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  testWidgets('Neutral age screen displays before auth and enforces child mode',
      (WidgetTester tester) async {
    tester.view.physicalSize = const Size(1080, 2200);
    tester.view.devicePixelRatio = 2.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    SharedPreferences.setMockInitialValues({});
    final store = NuboStore();
    store.isInitialized = true;

    await tester.pumpWidget(NuboApp(store: store));
    await tester.pump();

    expect(find.text('Enter your birth year'), findsOneWidget);
    expect(find.text('Continue with Google'), findsNothing);

    final under13Year = (DateTime.now().year - 9).toString();
    await tester.enterText(find.byType(TextField), under13Year);
    await tester.tap(find.text('Continue'));
    await tester.pump();

    expect(store.ageVerified, isTrue);
    expect(store.isChildMode, isTrue);
    expect(store.isGuest, isTrue);
    expect(store.ads.childDirected, isTrue);
    expect(find.text('Continue with Google'), findsNothing);

    store.dispose();
  });

  testWidgets('Nubo auth gate renders cleanly after initialization',
      (WidgetTester tester) async {
    final store = NuboStore();
    store.isInitialized = true;
    store.ageVerified = true;

    await tester.pumpWidget(NuboApp(store: store));
    await tester.pump();

    expect(find.byType(NuboWordmark), findsOneWidget);
    expect(find.text('Continue with Google'), findsOneWidget);
    expect(find.text('Play as Guest'), findsOneWidget);

    store.dispose();
  });

  testWidgets('Auth gate language flag shows active locale and toggles',
      (WidgetTester tester) async {
    final store = NuboStore();
    store.isInitialized = true;
    store.ageVerified = true;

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

  testWidgets('Guest mode grants full access without persisting progress',
      (WidgetTester tester) async {
    SharedPreferences.setMockInitialValues({});
    final store = NuboStore();
    store.isInitialized = true;
    store.ageVerified = true;

    await tester.pumpWidget(NuboApp(store: store));
    await tester.pump();

    await tester.ensureVisible(find.text('Play as Guest'));
    await tester.tap(find.text('Play as Guest'));
    await tester.pump();

    expect(store.isGuest, isTrue);
    expect(store.user, isNotNull);

    final startCoins = store.coins;
    store.petNubo();
    expect(store.coins, startCoins + 1);

    final prefs = await SharedPreferences.getInstance();
    expect(prefs.getString('nubo_local_save_v1'), isNull);

    await store.signOut();
    expect(store.user, isNull);
    expect(store.isGuest, isFalse);

    store.dispose();
  });
}
