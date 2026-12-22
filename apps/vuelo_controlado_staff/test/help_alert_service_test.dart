import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:vuelo_controlado_staff/models/event_model.dart';
import 'package:vuelo_controlado_staff/models/user_model.dart';
import 'package:vuelo_controlado_staff/services/auth_service.dart';
import 'package:vuelo_controlado_staff/services/demo_data.dart';
import 'package:vuelo_controlado_staff/services/event_service.dart';
import 'package:vuelo_controlado_staff/services/help_alert_service.dart';
import 'package:vuelo_controlado_staff/services/storage_service.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  UserModel makeUser(String id, String first, String last) {
    return UserModel(
      id: id,
      email: '$id@vuelocontrolado.org',
      password: 'pass',
      firstName: first,
      lastName: last,
      documentType: 'DNI',
      documentNumber: '12345678',
      birthDate: DateTime(1995, 1, 1),
      phone: '1122334455',
      roles: const [AppRoles.miembro],
      createdAt: DateTime.now(),
    );
  }

  EventModel makeOngoingEvent({
    required String id,
    required List<String> staffIds,
    List<String> confirmedStaffIds = const [],
    List<String> absentStaffIds = const [],
  }) {
    final now = DateTime.now();
    final start = now.subtract(const Duration(hours: 1));
    final end = now.add(const Duration(hours: 3));
    String fmt(DateTime dt) =>
        '${dt.hour.toString().padLeft(2, '0')}:${dt.minute.toString().padLeft(2, '0')}';

    return EventModel(
      id: id,
      name: 'Evento En Curso',
      date: DateTime(start.year, start.month, start.day),
      startTime: fmt(start),
      doorsOpenTime: fmt(start),
      endTime: fmt(end),
      location: 'Club Central',
      staffIds: staffIds,
      confirmedStaffIds: confirmedStaffIds,
      absentStaffIds: absentStaffIds,
      createdBy: 'admin',
      createdByName: 'Admin',
      createdAt: now,
    );
  }

  group('HelpAlertService', () {
    test('getRecipientIds excludes sender and absent staff', () {
      final event = makeOngoingEvent(
        id: 'evt-1',
        staffIds: const ['u1', 'u2', 'u3', 'u4'],
        confirmedStaffIds: const ['u1', 'u2', 'u3'],
        absentStaffIds: const ['u3'],
      );

      final recipients = HelpAlertService.getRecipientIds(event, 'u1');
      expect(recipients, ['u2']);
    });

    test('getRecipientIds falls back to staffIds when confirmedStaffIds is empty',
        () {
      final event = makeOngoingEvent(
        id: 'evt-2',
        staffIds: const ['u1', 'u2', 'u3'],
        confirmedStaffIds: const [],
        absentStaffIds: const ['u3'],
      );

      final recipients = HelpAlertService.getRecipientIds(event, 'u1');
      expect(recipients, ['u2']);
    });

    test('sendUrgentHelpAlert fails cleanly when user has no ongoing event',
        () async {
      SharedPreferences.setMockInitialValues({});
      final storage = await StorageService.init();
      final authService = AuthService(storage);
      final eventService = EventService(storage, authService: authService);
      final helpService = HelpAlertService(
        eventService: eventService,
        authService: authService,
        enableFirestoreListener: false,
      );

      final sender = makeUser('u1', 'Leo', 'B');
      final result = await helpService.sendUrgentHelpAlert(sender);

      expect(result.success, isFalse);
      expect(result.errorMessage, isNotNull);
    });

    test('demo mode sends alert, prevents duplicates, tracks responses and resolves',
        () async {
      SharedPreferences.setMockInitialValues({});
      final storage = await StorageService.init();
      final authService = AuthService(storage);
      await authService.login(DemoData.demoEmail, DemoData.demoPassword);

      final eventService = EventService(storage, authService: authService);
      final demoUser = authService.currentUser!;

      // Crear un evento explícitamente en curso en este horario para que el test sea determinista
      final now = DateTime.now();
      final start = now.subtract(const Duration(hours: 1));
      final end = now.add(const Duration(hours: 3));
      String fmt(DateTime dt) =>
          '${dt.hour.toString().padLeft(2, '0')}:${dt.minute.toString().padLeft(2, '0')}';

      await eventService.createEvent(
        name: 'Evento Demo Activo',
        date: DateTime(start.year, start.month, start.day),
        startTime: fmt(start),
        doorsOpenTime: fmt(start),
        endTime: fmt(end),
        location: 'Sede Test',
        currentUser: demoUser,
      );
      final createdEvent = eventService.events.firstWhere(
        (e) => e.name == 'Evento Demo Activo',
      );
      await eventService.confirmStaffMember(
        eventId: createdEvent.id,
        userId: demoUser.id,
        currentUser: demoUser,
      );

      final helpService = HelpAlertService(
        eventService: eventService,
        authService: authService,
        enableFirestoreListener: false,
      );

      final firstResult = await helpService.sendUrgentHelpAlert(demoUser);

      expect(firstResult.success, isTrue);
      expect(firstResult.alreadyActive, isFalse);
      expect(firstResult.alert, isNotNull);
      expect(helpService.activeAlertsForCurrentUser.length, 1);

      // Segundo envío mientras sigue activa devuelve alreadyActive
      final secondResult = await helpService.sendUrgentHelpAlert(demoUser);
      expect(secondResult.success, isTrue);
      expect(secondResult.alreadyActive, isTrue);
      expect(helpService.activeAlertsForCurrentUser.length, 1);

      // Actualizar nota post-envío
      await helpService.updateAlertNote(firstResult.alert!.id, 'Estoy en barra');
      expect(helpService.activeAlertsForCurrentUser.first.note, 'Estoy en barra');

      // Compañero marca "Voy en camino"
      final responder = makeUser('u-resp', 'María', 'Gómez');
      await helpService.markOnMyWay(firstResult.alert!.id, responder);
      expect(
        helpService.activeAlertsForCurrentUser.first.respondingUserIds,
        contains('u-resp'),
      );

      // Resolver alerta
      await helpService.resolveAlert(firstResult.alert!.id, demoUser);
      expect(helpService.activeAlertsForCurrentUser, isEmpty);
    });
  });
}
