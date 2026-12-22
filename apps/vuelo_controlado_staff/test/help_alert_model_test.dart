import 'package:flutter_test/flutter_test.dart';
import 'package:vuelo_controlado_staff/models/help_alert_model.dart';

void main() {
  group('HelpAlertModel', () {
    test('serializes and deserializes all fields via toJson / fromJson', () {
      final createdAt = DateTime(2026, 11, 12, 23, 30);
      final resolvedAt = DateTime(2026, 11, 12, 23, 45);
      final alert = HelpAlertModel(
        id: 'alert-1',
        eventId: 'evt-1',
        eventName: 'Fiesta Central',
        senderId: 'user-1',
        senderName: 'Ana López',
        partnerName: 'Carlos Ruiz',
        note: 'Estoy en barra principal',
        status: HelpAlertModel.statusResolved,
        respondingUserIds: const ['user-2', 'user-3'],
        respondingUserNames: const ['Sofía Díaz', 'Lucas Pérez'],
        resolvedByUserId: 'user-2',
        resolvedByUserName: 'Sofía Díaz',
        createdAt: createdAt,
        resolvedAt: resolvedAt,
      );

      final json = alert.toJson();
      final decoded = HelpAlertModel.fromJson(json);

      expect(decoded.id, 'alert-1');
      expect(decoded.eventId, 'evt-1');
      expect(decoded.eventName, 'Fiesta Central');
      expect(decoded.senderId, 'user-1');
      expect(decoded.senderName, 'Ana López');
      expect(decoded.partnerName, 'Carlos Ruiz');
      expect(decoded.note, 'Estoy en barra principal');
      expect(decoded.isResolved, isTrue);
      expect(decoded.isActive, isFalse);
      expect(decoded.respondingUserIds, ['user-2', 'user-3']);
      expect(decoded.respondingUserNames, ['Sofía Díaz', 'Lucas Pérez']);
      expect(decoded.isUserResponding('user-2'), isTrue);
      expect(decoded.isUserResponding('user-99'), isFalse);
      expect(decoded.resolvedByUserName, 'Sofía Díaz');
      expect(decoded.createdAt, createdAt);
      expect(decoded.resolvedAt, resolvedAt);
    });
  });
}
