import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:vuelo_controlado_staff/widgets/profile_hold_fab.dart';

void main() {
  Widget buildTestApp({
    required VoidCallback onTap,
    required VoidCallback onHoldComplete,
  }) {
    return MaterialApp(
      home: Scaffold(
        body: Center(
          child: ProfileHoldFAB(
            isSelected: true,
            onTap: onTap,
            onHoldComplete: onHoldComplete,
            holdDuration: const Duration(milliseconds: 500),
            holdThreshold: const Duration(milliseconds: 100),
          ),
        ),
      ),
    );
  }

  group('ProfileHoldFAB', () {
    testWidgets('quick tap invokes onTap and not onHoldComplete', (tester) async {
      int tapCount = 0;
      int holdCount = 0;

      await tester.pumpWidget(
        buildTestApp(
          onTap: () => tapCount++,
          onHoldComplete: () => holdCount++,
        ),
      );

      await tester.tap(find.byType(ProfileHoldFAB));
      await tester.pumpAndSettle();

      expect(tapCount, 1);
      expect(holdCount, 0);
    });

    testWidgets('releasing before holdDuration cancels without firing either',
        (tester) async {
      int tapCount = 0;
      int holdCount = 0;

      await tester.pumpWidget(
        buildTestApp(
          onTap: () => tapCount++,
          onHoldComplete: () => holdCount++,
        ),
      );

      final gesture = await tester.startGesture(
        tester.getCenter(find.byType(ProfileHoldFAB)),
      );
      await tester.pump(const Duration(milliseconds: 250));
      await gesture.up();
      await tester.pumpAndSettle();

      expect(tapCount, 0);
      expect(holdCount, 0);
    });

    testWidgets('holding for full holdDuration fires onHoldComplete',
        (tester) async {
      int tapCount = 0;
      int holdCount = 0;

      await tester.pumpWidget(
        buildTestApp(
          onTap: () => tapCount++,
          onHoldComplete: () => holdCount++,
        ),
      );

      final gesture = await tester.startGesture(
        tester.getCenter(find.byType(ProfileHoldFAB)),
      );
      await tester.pump(const Duration(milliseconds: 150));
      await tester.pump(const Duration(milliseconds: 600));
      await gesture.up();
      await tester.pumpAndSettle();

      expect(tapCount, 0);
      expect(holdCount, 1);
      expect(find.text('Enviando alerta SOS...'), findsNothing);
    });

    testWidgets(
        'shows centered SOS overlay feedback during hold and removes it on release',
        (tester) async {
      await tester.pumpWidget(
        buildTestApp(
          onTap: () {},
          onHoldComplete: () {},
        ),
      );

      expect(find.text('Enviando alerta SOS...'), findsNothing);

      final gesture = await tester.startGesture(
        tester.getCenter(find.byType(ProfileHoldFAB)),
      );
      await tester.pump(const Duration(milliseconds: 150));

      // Overlay should now be visible in the center of the screen
      expect(find.text('Enviando alerta SOS...'), findsOneWidget);
      expect(find.byIcon(Icons.sos_rounded), findsNWidgets(2));

      await gesture.up();
      await tester.pumpAndSettle();

      expect(find.text('Enviando alerta SOS...'), findsNothing);
    });
  });
}
